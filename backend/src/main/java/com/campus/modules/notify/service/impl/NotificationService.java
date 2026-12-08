package com.campus.modules.notify.service.impl;

import com.campus.common.api.*;
import com.campus.common.constant.CampusConstants;
import com.campus.common.exception.BizException;
import com.campus.common.util.Ids;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.notify.mapper.NotifyMapper;
import com.campus.modules.notify.model.NotifyModels.*;
import com.campus.modules.notify.service.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import java.time.*;
import java.util.*;

/** Transactional outbox implementation, using the group's existing MyBatis and identity contracts. */
@Service
public class NotificationService implements NotificationOutboxService, NotificationReadService {
    private final NotifyMapper mapper; private final ObjectMapper json;
    public NotificationService(NotifyMapper mapper,ObjectMapper json){this.mapper=mapper;this.json=json;}
    public record Payload(String templateCode, Map<String,String> parameters, String targetPath) {}
    @Override @Transactional
    public void append(Event e){
        if(e==null||blank(e.eventId())||blank(e.recipientId())||blank(e.bizType())||blank(e.bizId())||blank(e.templateCode())||!"IN_APP".equals(e.channel()))throw new BizException(ErrorCode.PARAM_INVALID,"无效的站内通知事件");
        // Existing reservation event keys can exceed 64 characters. Normalize only long keys deterministically.
        String eid=e.eventId().length()>64?com.campus.framework.security.PasswordHasher.sha256(e.eventId()):e.eventId();
        String payload;try{payload=json.writeValueAsString(new Payload(e.templateCode(),e.parameters(),safePath(e.targetPath())));}catch(Exception ex){throw new BizException(ErrorCode.PARAM_INVALID,"通知内容无法编码");}
        if(payload.length()>32000)throw new BizException(ErrorCode.PARAM_INVALID,"通知内容过长");
        if(mapper.existsEvent(eid,e.recipientId(),e.channel())>0)return;
        try{mapper.insert(new Outbox(Ids.next(),eid,e.recipientId(),e.channel(),e.bizType(),e.bizId(),payload,"PENDING",0,null,null,now()));}
        catch(DuplicateKeyException ex){if(mapper.existsEvent(eid,e.recipientId(),e.channel())==0)throw ex;}
    }
    @Transactional(propagation=Propagation.REQUIRES_NEW)
    public void deliverOne(String id){
        Outbox row=mapper.lock(id);if(row==null||!"PENDING".equals(row.status())||(row.nextAttemptAt()!=null&&row.nextAttemptAt().isAfter(now())))return;
        if(mapper.messageExists(id)>0){mapper.delivered(id);return;}
        Payload payload;try{payload=json.readValue(row.payloadJson(),Payload.class);}catch(Exception e){throw new IllegalArgumentException("通知载荷无效");}
        Template t=mapper.template(payload.templateCode());Map<String,String> values=payload.parameters()==null?Map.of():payload.parameters();
        if(t!=null&&!t.enabled())throw new IllegalStateException("通知模板已停用");
        String title=t==null?values.getOrDefault("title",fallbackTitle(row.bizType())):render(t.titleTemplate(),values);
        String body=t==null?values.getOrDefault("body","业务状态已更新"+(values.containsKey("status")?"："+values.get("status"):"，请查看详情。")):render(t.bodyTemplate(),values);
        mapper.insertMessage(new Message(Ids.next(),row.id(),row.recipientId(),limit(title,255),limit(body,4000),safePath(payload.targetPath()),null,now()));
        if(mapper.delivered(id)!=1)throw new BizException(ErrorCode.BIZ_CONFLICT_STATE);
    }
    @Transactional(propagation=Propagation.REQUIRES_NEW)
    public void recordFailure(String id,String error){Outbox row=mapper.lock(id);if(row==null||!"PENDING".equals(row.status()))return;int n=row.attempts()+1;mapper.failed(id,n,n>=5?"FAILED":"PENDING",n>=5?null:now().plusSeconds(Math.min(300,5L*(1L<<n))),limit(error,200));}
    public List<String> due(){return mapper.due(now(),50);}
    @Override public PageResult<MessageView> messages(PageQuery page,Actor actor){requireActor(actor);return PageResult.of(mapper.messages(actor.accountId(),page.offset(),page.size()).stream().map(NotificationService::view).toList(),mapper.messageCount(actor.accountId()),page);}
    public MessageView detail(String id,Actor actor){requireActor(actor);Message row=mapper.message(id,actor.accountId());if(row==null)throw new BizException(ErrorCode.BIZ_NOT_FOUND);return view(row);}
    @Override @Transactional public void markRead(String id,Actor actor){requireActor(actor);if(mapper.markRead(id,actor.accountId())!=1&&mapper.message(id,actor.accountId())==null)throw new BizException(ErrorCode.BIZ_NOT_FOUND);}
    public List<Template> templates(Actor actor){manager(actor);return mapper.templates();}
    @Transactional public Template save(TemplateInput input,Actor actor){manager(actor);Template old=mapper.template(input.templateCode());Template t=new Template(old==null?Ids.next():old.id(),input.templateCode(),input.titleTemplate(),input.bodyTemplate(),input.enabled()==null||input.enabled());if(old==null)mapper.insertTemplate(t,actor.accountId());else mapper.updateTemplate(t,actor.accountId());return t;}
    public PageResult<Delivery> deliveries(PageQuery p,String status,Actor actor){manager(actor);if(status!=null&&!status.isBlank()&&!Set.of("PENDING","DELIVERED","FAILED").contains(status))throw new BizException(ErrorCode.PARAM_INVALID);return PageResult.of(mapper.deliveries(status,p.offset(),p.size()).stream().map(r->new Delivery(r.id(),r.bizType(),r.bizId(),r.recipientId(),r.channel(),r.status(),r.attempts(),epochNullable(r.nextAttemptAt()),r.lastError(),epoch(r.createdAt()))).toList(),mapper.deliveryCount(status),p);}
    @Transactional public void retry(String id,Actor actor){manager(actor);if(mapper.retry(id)!=1)throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,"仅失败的通知可重试");}
    private static MessageView view(Message m){return new MessageView(m.id(),m.title(),m.body(),m.targetPath(),epoch(m.createdAt()),epochNullable(m.readAt()));}
    private static long epoch(LocalDateTime v){return v.atZone(CampusConstants.CAMPUS_ZONE).toInstant().toEpochMilli();}
    private static Long epochNullable(LocalDateTime v){return v==null?null:epoch(v);}
    private static LocalDateTime now(){return LocalDateTime.now(CampusConstants.CAMPUS_ZONE);}
    private static void requireActor(Actor a){if(a==null||blank(a.accountId()))throw new BizException(ErrorCode.AUTH_UNAUTHORIZED);}
    private static void manager(Actor a){requireActor(a);if(!"admin".equals(a.role())||a.scopes().stream().noneMatch(s->"ALL".equals(s.type())&&"*".equals(s.id())))throw new BizException(ErrorCode.AUTH_FORBIDDEN);}
    private static String fallbackTitle(String biz){return switch(biz.toUpperCase(Locale.ROOT)){case "RESERVATION"->"场地预约通知";case "LEAVE"->"请假办理通知";case "FEEDBACK"->"意见反馈通知";case "REPAIR"->"校园报修通知";case "LOSTFOUND"->"失物招领通知";default->"校园业务通知";};}
    private static String render(String tpl,Map<String,String> p){String r=tpl;for(var e:p.entrySet()){r=r.replace("${"+e.getKey()+"}",e.getValue()).replace("{{"+e.getKey()+"}}",e.getValue());}return r;}
    private static String safePath(String path){return path!=null&&path.length()<=255&&path.matches("/p/[MA][0-9]{2}(\\?[A-Za-z0-9_=&%.-]+)?")?path:null;}
    private static boolean blank(String s){return s==null||s.isBlank();}
    private static String limit(String s,int n){return s==null?"":s.substring(0,Math.min(s.length(),n));}
}
