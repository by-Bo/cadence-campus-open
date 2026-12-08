package com.campus.modules.portal.service;
import com.campus.common.api.*;
import com.campus.common.exception.BizException;
import com.campus.common.util.Ids;
import com.campus.framework.aop.*;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.portal.dto.PortalModels.*;
import com.campus.modules.portal.mapper.PortalMapper;
import com.campus.modules.portal.model.GuideChanged;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import java.time.*;
import java.util.*;
@Service
public class PortalService implements GuideReadService {
    public static final ZoneId ZONE=ZoneId.of("Asia/Shanghai");
    private static final Set<String> ROLES=Set.of("student","teacher","counselor","academic","logistics","technician","operator","admin");
    private static final Set<String> SCOPES=Set.of("ALL","COLLEGE","CLASS","BUILDING","SPACE","SELF");
    private final PortalMapper mapper; private final ActorAccess actors; private final ApplicationEventPublisher events;
    public PortalService(PortalMapper mapper,ActorAccess actors,ApplicationEventPublisher events){this.mapper=mapper;this.actors=actors;this.events=events;}
    public static LocalDateTime now(){return LocalDateTime.now(ZONE);}
    /** Authoring is intentionally school-wide admin only until the identity owner grants finer authoring roles. */
    public static void requireManager(Actor actor){if(!"admin".equals(actor.role())||actor.scopes().stream().noneMatch(s->"ALL".equals(s.type())&&"*".equals(s.id()))) throw new BizException(ErrorCode.AUTH_FORBIDDEN);}
    public static String roles(Audience audience){
        if(audience==null||audience.visibleRoles()==null||audience.visibleRoles().isEmpty()||(audience.scopeType()==null||!SCOPES.contains(audience.scopeType()))||audience.scopeId()==null||audience.scopeId().isBlank()||audience.scopeId().length()>64||("ALL".equals(audience.scopeType())!="*".equals(audience.scopeId()))) throw new BizException(ErrorCode.PARAM_INVALID,"受众范围无效");
        if(audience.visibleRoles().equals(List.of("*"))) return "*";
        if(audience.visibleRoles().stream().anyMatch(role->role==null||!ROLES.contains(role))) throw new BizException(ErrorCode.PARAM_INVALID,"受众身份无效");
        return ","+String.join(",",new TreeSet<>(audience.visibleRoles()))+",";
    }
    private Actor actor(boolean admin){Actor a=actors.require();if(admin)requireManager(a);return a;}
    private Actor noticeActor(boolean admin){
        Actor a=actors.require();if(!admin)return a;
        if("admin".equals(a.role()))requireManager(a);
        else if(!"counselor".equals(a.role())||a.scopes().stream().noneMatch(s->Set.of("CLASS","COLLEGE").contains(s.type())))
            throw new BizException(ErrorCode.AUTH_FORBIDDEN);
        return a;
    }
    private String noticeRoles(Actor a,Audience audience){
        String value=roles(audience);
        if(!"admin".equals(a.role()) && (!Set.of("CLASS","COLLEGE").contains(audience.scopeType())||a.scopes().stream().noneMatch(s->audience.scopeType().equals(s.type())&&audience.scopeId().equals(s.id()))))
            throw new BizException(ErrorCode.AUTH_FORBIDDEN,"只能面向本人授权的班级或学院发布公告");
        return value;
    }
    private static <T>T found(T v){if(v==null) throw new BizException(ErrorCode.BIZ_NOT_FOUND);return v;}
    private static void changed(int n){if(n!=1)throw new BizException(ErrorCode.BIZ_CONFLICT_STATE);}
    @DataScope public PageResult<NoticeView> notices(boolean admin,String q,PageQuery page){var a=noticeActor(admin);return PageResult.of(mapper.notices(a,admin,q,page.offset(),page.size()),mapper.countNotices(a,admin,q),page);}
    @DataScope public NoticeView notice(boolean admin,String id){return found(mapper.notice(noticeActor(admin),admin,id));}
    @DataScope public PageResult<GuideView> guides(boolean admin,String q,PageQuery page){var a=actor(admin);var t=now();return PageResult.of(mapper.guides(a,admin,q,t,page.offset(),page.size()),mapper.countGuides(a,admin,q,t),page);}
    @DataScope public GuideView guide(boolean admin,String id){return found(mapper.guide(actor(admin),admin,id,now()));}
    @Transactional @DataScope public void markRead(String noticeId){var a=actor(false);found(mapper.notice(a,false,noticeId));try{mapper.readNotice(Ids.next(),noticeId,a.accountId());}catch(DuplicateKeyException ignored){}}
    @Transactional @DataScope @AuditLog(module="portal",action="NOTICE_CREATE") public NoticeView createNotice(NoticeInput input){var a=noticeActor(true);String id=Ids.next();mapper.createNotice(id,input.title(),input.body(),noticeRoles(a,input.audience()),input.audience().scopeType(),input.audience().scopeId(),a.accountId());return found(mapper.notice(a,true,id));}
    @Transactional @DataScope @AuditLog(module="portal",action="NOTICE_EDIT") public NoticeView editNotice(String id,NoticeInput input){var a=noticeActor(true);found(mapper.notice(a,true,id));changed(mapper.updateNotice(id,input.title(),input.body(),noticeRoles(a,input.audience()),input.audience().scopeType(),input.audience().scopeId(),a.accountId()));return found(mapper.notice(a,true,id));}
    @Transactional @DataScope @AuditLog(module="portal",action="NOTICE_STATUS") public NoticeView noticeStatus(String id,boolean publish){var a=noticeActor(true);found(mapper.notice(a,true,id));changed(mapper.noticeStatus(id,publish?"DRAFT":"PUBLISHED",publish?"PUBLISHED":"WITHDRAWN",a.accountId()));return found(mapper.notice(a,true,id));}
    @Transactional @DataScope @AuditLog(module="portal",action="GUIDE_CREATE") public GuideView createGuide(GuideInput input){var a=actor(true);String id=Ids.next();mapper.createGuide(id,input.guideCode(),input.title(),a.accountId());return addVersion(id,input,a);}
    @Transactional @DataScope @AuditLog(module="portal",action="GUIDE_VERSION") public GuideView newVersion(String id,GuideInput input){
        var a=actor(true);found(mapper.lockGuide(id));var current=found(mapper.guide(a,true,id,now()));
        if(!current.id().equals(id)||!current.guideCode().equals(input.guideCode())||!current.title().equals(input.title()))
            throw new BizException(ErrorCode.PARAM_INVALID,"指南编码与标题不可在新增版本时变更");
        return addVersion(id,input,a);
    }
    private GuideView addVersion(String id,GuideInput in,Actor a){
        found(mapper.lockGuide(id));
        if(in.effectiveFrom()!=null&&in.effectiveTo()!=null&&!in.effectiveFrom().isBefore(in.effectiveTo()))throw new BizException(ErrorCode.PARAM_INVALID,"生效期无效");
        String version=Ids.next();mapper.createVersion(version,id,mapper.latestVersion(id)+1,in.content(),roles(in.audience()),in.audience().scopeType(),in.audience().scopeId(),in.effectiveFrom(),in.effectiveTo(),a.accountId());return found(mapper.guide(a,true,version,now()));
    }
    @Transactional(isolation=Isolation.READ_COMMITTED) @DataScope @AuditLog(module="portal",action="GUIDE_STATUS") public GuideView guideStatus(String versionId,boolean publish){
        var a=actor(true);var v=found(mapper.guide(a,true,versionId,now()));if(!v.versionId().equals(versionId))throw new BizException(ErrorCode.PARAM_INVALID,"需指定指南版本ID");found(mapper.lockGuide(v.id()));
        // Reload after the guide-row lock so a competing publish/withdraw cannot operate on stale state.
        v=found(mapper.guide(a,true,versionId,now()));
        if(!(publish?"DRAFT":"PUBLISHED").equals(v.status()))throw new BizException(ErrorCode.BIZ_CONFLICT_STATE);
        if(publish){ if(v.effectiveTo()!=null&&!v.effectiveTo().isAfter(now()))throw new BizException(ErrorCode.PARAM_INVALID,"指南已经过期");
            if(v.effectiveFrom()!=null&&v.effectiveFrom().isAfter(now()))throw new BizException(ErrorCode.PARAM_INVALID,"暂不支持提前发布，请在生效日发布");
            for(String previous:mapper.publishedVersions(v.id(),versionId)){changed(mapper.guideStatus(previous,"PUBLISHED","WITHDRAWN",a.accountId()));var old=found(mapper.guide(a,true,previous,now()));events.publishEvent(new GuideChanged(old,false,a.accountId()));}
        }
        changed(mapper.guideStatus(versionId,publish?"DRAFT":"PUBLISHED",publish?"PUBLISHED":"WITHDRAWN",a.accountId()));var updated=found(mapper.guide(a,true,versionId,now()));events.publishEvent(new GuideChanged(updated,publish,a.accountId()));return updated;
    }
    @Override public List<GuideSection> visibleSections(String query,Actor actor){
        // All pages receive exact persisted version and anchors, not synthetic policy.
        return mapper.guides(actor,false,query,now(),0,30).stream().flatMap(v->sections(v).stream()).limit(30).toList();
    }
    public static List<GuideSection> sections(GuideView v){
        List<GuideSection> out=new ArrayList<>();int i=0;
        for(String para:v.content().split("\\R+")){
            String text=para.strip();if(text.isBlank())continue;
            for(int start=0;start<text.length();){
                int count=Math.min(600,text.codePointCount(start,text.length()));int end=text.offsetByCodePoints(start,count);
                out.add(new GuideSection(v.id(),v.versionId(),v.title(),"section-"+(++i),text.substring(start,end)));start=end;
            }
        }
        return List.copyOf(out);
    }
}
