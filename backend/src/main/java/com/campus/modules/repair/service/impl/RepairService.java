package com.campus.modules.repair.service.impl;
import com.campus.common.api.*;
import com.campus.common.constant.CampusConstants;
import com.campus.common.exception.BizException;
import com.campus.common.util.Ids;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.framework.security.CampusDomainAccess;
import com.campus.modules.notify.service.NotificationOutboxService;
import com.campus.modules.repair.mapper.RepairMapper;
import com.campus.modules.repair.model.RepairModels.*;
import com.campus.modules.repair.service.RepairReadService;
import com.campus.modules.system.service.SystemReadService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import java.time.*;
import java.util.*;
@Service
public class RepairService implements RepairReadService {
 private final RepairMapper mapper;private final NotificationOutboxService notify;private final SystemReadService system;
 public RepairService(RepairMapper mapper,NotificationOutboxService notify,SystemReadService system){this.mapper=mapper;this.notify=notify;this.system=system;}
 @Transactional public View create(Create input,Actor actor){CampusDomainAccess.authenticated(actor);if(!Set.of("student","teacher").contains(actor.role()))throw new BizException(ErrorCode.AUTH_FORBIDDEN);Place place=place(input.spaceId());String id=Ids.next();Order row=new Order(id,actor.accountId(),place.id(),null,input.categoryCode().trim(),input.description().trim(),"SUBMITTED",0,null,null,now(),place.buildingCode(),place.spaceCode(),place.name());mapper.insert(row);String action=action(row.id(),actor.accountId(),"SUBMIT",null,"SUBMITTED","提交报修");event(action,row.reporterId(),id,"REPAIR_SUBMIT","报修已提交","您的工单已进入待处理队列。","/p/M20?id="+id);var candidates=mapper.matches(place.id(),row.categoryCode());if(candidates.size()==1&&mapper.validTechnician(candidates.get(0).technicianId(),place.buildingCode())>0){transition(mapper.lock(id),null,"AUTO_DISPATCH","DISPATCHED",candidates.get(0).technicianId(),null,null,"自动派单");}return view(mapper.find(id),true);}
 @Transactional public View dispatch(String id,Dispatch input,Actor actor){Order r=locked(id);requireManager(r,actor);check(r,"SUBMITTED","DISPATCHED","RETURNED","REPAIR");if(mapper.validTechnician(input.technicianId(),r.buildingCode())==0)throw new BizException(ErrorCode.PARAM_INVALID,"维修员未启用或不具有对应楼栋范围");return transition(r,actor.accountId(),"DISPATCH","DISPATCHED",input.technicianId(),null,null,input.reason());}
 @Transactional public View accept(String id,Actor actor){Order r=locked(id);requireTechnician(r,actor);check(r,"DISPATCHED");return transition(r,actor.accountId(),"ACCEPT","PROCESSING",r.technicianId(),now(),null,"维修员接单");}
 @Transactional public View returnTask(String id,Note n,Actor actor){Order r=locked(id);requireTechnician(r,actor);check(r,"DISPATCHED","PROCESSING");if(n==null||n.reason()==null||n.reason().isBlank())throw new BizException(ErrorCode.PARAM_INVALID,"请填写退回原因");return transition(r,actor.accountId(),"RETURN","RETURNED",null,null,null,n.reason());}
 @Transactional public View finish(String id,Note n,Actor actor){Order r=locked(id);requireTechnician(r,actor);check(r,"PROCESSING");return transition(r,actor.accountId(),"FINISH","FINISHED",r.technicianId(),r.acceptedAt(),now(),n==null?"维修完成":n.reason());}
 @Transactional public View confirm(String id,Actor actor){Order r=locked(id);requireOwner(r,actor);check(r,"FINISHED");return transition(r,actor.accountId(),"CONFIRM","CONFIRMED",r.technicianId(),r.acceptedAt(),r.completedAt(),"报修人确认结案");}
 @Transactional public View reopen(String id,Note n,Actor actor){Order r=locked(id);requireOwner(r,actor);check(r,"FINISHED","CONFIRMED");if(n==null||n.reason()==null||n.reason().isBlank())throw new BizException(ErrorCode.PARAM_INVALID,"请填写返修原因");return transition(r,actor.accountId(),"REOPEN","REPAIR",null,null,null,n.reason());}
 public PageResult<View> mine(PageQuery p,String status,Actor actor){CampusDomainAccess.authenticated(actor);return paged(p,actor.accountId(),null,status,null);}
 public PageResult<View> tasks(PageQuery p,String status,Actor actor){CampusDomainAccess.authenticated(actor);if(!"technician".equals(actor.role()))throw new BizException(ErrorCode.AUTH_FORBIDDEN);return paged(p,null,actor.accountId(),status,CampusDomainAccess.buildings(actor,"technician"));}
 public PageResult<View> manage(PageQuery p,String status,Actor actor){return paged(p,null,null,status,CampusDomainAccess.buildings(actor,"logistics"));}
 public View detail(String id,Actor actor){Order r=found(id);if(!canRead(r,actor))throw new BizException(ErrorCode.BIZ_NOT_FOUND);return view(r,true);}
 public boolean canRead(String id,Actor actor){Order r=mapper.find(id);return r!=null&&canRead(r,actor);}
 public boolean canAttach(String id,Actor actor){Order r=mapper.find(id);return r!=null&&canRead(r,actor)&&!"CONFIRMED".equals(r.status());}
 public List<Rule> rules(Actor actor){return mapper.rules(CampusDomainAccess.buildings(actor,"logistics"));}
 public List<Technician> technicians(Actor actor){return mapper.technicians(CampusDomainAccess.buildings(actor,"logistics"));}
 @Transactional public Rule saveRule(RuleInput input,Actor actor){Place place=place(input.spaceId());if(!CampusDomainAccess.inBuilding(actor,"logistics",place.buildingCode()))throw new BizException(ErrorCode.AUTH_FORBIDDEN);if(mapper.validTechnician(input.technicianId(),place.buildingCode())==0)throw new BizException(ErrorCode.PARAM_INVALID,"维修员不属于该楼栋");mapper.lockSpace(place.id());String old=mapper.ruleId(place.id(),input.categoryCode());Rule r=new Rule(old==null?Ids.next():old,place.id(),input.technicianId(),input.categoryCode(),input.enabled()==null||input.enabled(),place.buildingCode(),place.spaceCode());if(old==null)mapper.createRule(r,actor.accountId());else mapper.updateRule(r,actor.accountId());return r;}
 public List<String> due(){return mapper.due(now().minusHours(autoConfirmHours()));}
 @Transactional(propagation=Propagation.REQUIRES_NEW) public void autoConfirm(String id){Order r=mapper.lock(id);if(r!=null&&"FINISHED".equals(r.status())&&r.completedAt()!=null&&!r.completedAt().isAfter(now().minusHours(autoConfirmHours())))transition(r,null,"AUTO_CONFIRM","CONFIRMED",r.technicianId(),r.acceptedAt(),r.completedAt(),"超时自动确认");}
 @Override public List<RepairFact> facts(LocalDate from,LocalDate through,Actor actor){if(from==null||through==null||from.isAfter(through)||from.plusDays(370).isBefore(through))throw new BizException(ErrorCode.PARAM_INVALID);return mapper.facts(from.atStartOfDay(),through.plusDays(1).atStartOfDay(),CampusDomainAccess.buildings(actor,"logistics")).stream().map(r->new RepairFact(r.id(),r.spaceId(),r.categoryCode(),r.status(),epoch(r.createdAt()),nullable(r.acceptedAt()),nullable(r.completedAt()))).toList();}
 private PageResult<View> paged(PageQuery p,String reporter,String tech,String status,List<String> b){if(status!=null&&!status.isBlank()&&!Set.of("SUBMITTED","DISPATCHED","PROCESSING","RETURNED","FINISHED","CONFIRMED","REPAIR").contains(status))throw new BizException(ErrorCode.PARAM_INVALID);return PageResult.of(mapper.page(reporter,tech,status,b,p.offset(),p.size()).stream().map(r->view(r,false)).toList(),mapper.count(reporter,tech,status,b),p);}
 private View transition(Order r,String actor,String actionCode,String state,String tech,LocalDateTime accepted,LocalDateTime completed,String note){if(mapper.update(r.id(),r.version(),tech,state,accepted,completed,actor)!=1)throw new BizException(ErrorCode.BIZ_CONFLICT_STATE);String action=action(r.id(),actor,actionCode,r.status(),state,note);event(action,r.reporterId(),r.id(),"REPAIR_"+state,"报修进度更新","工单状态："+statusLabel(state),"/p/M20?id="+r.id());if(tech!=null&&!tech.equals(r.reporterId())&&("DISPATCHED".equals(state)||"REPAIR".equals(state)))event(action,tech,r.id(),"REPAIR_TASK","新的维修任务","请进入维修任务工作台查看。","/p/M21?id="+r.id());return view(mapper.find(r.id()),true);}
 private String action(String order,String actor,String code,String from,String to,String note){String id=Ids.next();mapper.action(id,order,actor,code,from,to,note==null?"":note);return id;}
 private void event(String event,String recipient,String id,String template,String title,String body,String path){notify.append(new NotificationOutboxService.Event(event,"REPAIR",id,recipient,"IN_APP",template,Map.of("title",title,"body",body),path));}
 private boolean canRead(Order r,Actor a){CampusDomainAccess.authenticated(a);return a.accountId().equals(r.reporterId())||("technician".equals(a.role())&&a.accountId().equals(r.technicianId())&&CampusDomainAccess.inBuilding(a,"technician",r.buildingCode()))||CampusDomainAccess.inBuilding(a,"logistics",r.buildingCode());}
 private void requireOwner(Order r,Actor a){CampusDomainAccess.authenticated(a);if(!a.accountId().equals(r.reporterId()))throw new BizException(ErrorCode.AUTH_FORBIDDEN);}
 private void requireTechnician(Order r,Actor a){CampusDomainAccess.authenticated(a);if(!"technician".equals(a.role())||!a.accountId().equals(r.technicianId())||!CampusDomainAccess.inBuilding(a,"technician",r.buildingCode()))throw new BizException(ErrorCode.AUTH_FORBIDDEN);}
 private void requireManager(Order r,Actor a){if(!CampusDomainAccess.inBuilding(a,"logistics",r.buildingCode()))throw new BizException(ErrorCode.AUTH_FORBIDDEN);}
 private Place place(String id){Place r=mapper.place(id);if(r==null||!r.enabled())throw new BizException(ErrorCode.BIZ_NOT_FOUND,"空间不存在或已停用");return r;}
 private Order found(String id){Order r=mapper.find(id);if(r==null)throw new BizException(ErrorCode.BIZ_NOT_FOUND);return r;}
 private Order locked(String id){Order r=mapper.lock(id);if(r==null)throw new BizException(ErrorCode.BIZ_NOT_FOUND);return r;}
 private static void check(Order r,String... states){if(!Arrays.asList(states).contains(r.status()))throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,"当前工单状态不允许该操作");}
 private int autoConfirmHours(){try{return Math.max(1,Math.min(720,Integer.parseInt(system.parameter("repair.auto_confirm_hours").orElse("72"))));}catch(NumberFormatException e){return 72;}}
 private View view(Order r,boolean detail){return new View(r.id(),r.reporterId(),r.spaceId(),r.spaceCode(),r.spaceName(),r.technicianId(),r.categoryCode(),r.description(),r.status(),r.version(),nullable(r.acceptedAt()),nullable(r.completedAt()),epoch(r.createdAt()),detail?mapper.actions(r.id()):List.of());}
 private static String statusLabel(String s){return switch(s){case "SUBMITTED"->"已提交";case "DISPATCHED"->"已派单";case "PROCESSING"->"处理中";case "RETURNED"->"已退回调度";case "FINISHED"->"已完工";case "CONFIRMED"->"已确认结案";case "REPAIR"->"待返修";default->s;};}
 private static LocalDateTime now(){return LocalDateTime.now(CampusConstants.CAMPUS_ZONE);}private static long epoch(LocalDateTime t){return t.atZone(CampusConstants.CAMPUS_ZONE).toInstant().toEpochMilli();}private static Long nullable(LocalDateTime t){return t==null?null:epoch(t);}
}
