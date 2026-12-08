package com.campus.modules.lostfound.service.impl;
import com.campus.common.api.*;
import com.campus.common.exception.BizException;
import com.campus.common.util.Ids;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.framework.security.CampusDomainAccess;
import com.campus.modules.lostfound.mapper.LostFoundMapper;
import com.campus.modules.lostfound.model.LostFoundModels.*;
import com.campus.modules.notify.service.NotificationOutboxService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.*;
@Service
public class LostFoundService {
 private final LostFoundMapper mapper;private final NotificationOutboxService notify;
 public LostFoundService(LostFoundMapper mapper,NotificationOutboxService notify){this.mapper=mapper;this.notify=notify;}
 @Transactional public View create(Create input,Actor a){CampusDomainAccess.authenticated(a);if(!Set.of("student","teacher").contains(a.role()))throw new BizException(ErrorCode.AUTH_FORBIDDEN);String space=null;if(input.spaceId()!=null&&!input.spaceId().isBlank()){space=mapper.space(input.spaceId());if(space==null)throw new BizException(ErrorCode.BIZ_NOT_FOUND,"空间不存在");}String id=Ids.next();mapper.insert(new Post(id,a.accountId(),space,input.postType(),input.title().trim(),input.description().trim(),"PENDING",null,null,null));return detail(id,a);}
 public PageResult<Post> posts(PageQuery q,boolean mine,String status,Actor a){CampusDomainAccess.authenticated(a);return list(q,mine?"MINE":"PUBLIC",a.accountId(),null,status);}
 public PageResult<Post> reviewQueue(PageQuery q,String status,Actor a){return list(q,"ADMIN",a.accountId(),CampusDomainAccess.buildings(a,"operator"),status);}
 private PageResult<Post> list(PageQuery q,String mode,String actor,List<String> scope,String status){return PageResult.of(mapper.page(mode,actor,scope,status,q.offset(),q.size()),mapper.count(mode,actor,scope,status),q);}
 public View detail(String id,Actor a){Post p=found(id);CampusDomainAccess.authenticated(a);boolean owner=owner(p,a),reviewer=reviewer(p,a);List<Claim> claims=mapper.claims(p.id());if(!owner&&!reviewer&&!"APPROVED".equals(p.status())&&claims.stream().noneMatch(c->c.claimantId().equals(a.accountId())))throw new BizException(ErrorCode.BIZ_NOT_FOUND);return new View(p,claims.stream().filter(c->owner||reviewer||a.accountId().equals(c.claimantId())).map(c->redact(c,(owner||reviewer)&&!"CLOSED".equals(p.status()))).toList(),owner,reviewer);}
 private Claim redact(Claim c,boolean reviewer){return new Claim(c.id(),c.postId(),c.claimantId(),reviewer&&!"RETURNED".equals(c.status())?c.verificationNote():null,c.status(),c.handedOverAt(),c.createdAt());}
 @Transactional public View review(String id,Decision input,Actor a){Post p=locked(id);if(!reviewer(p,a))throw new BizException(ErrorCode.AUTH_FORBIDDEN);requireState(p.status(),"PENDING");mapper.status(id,input.approved()?"APPROVED":"REJECTED",a.accountId());event(p.publisherId(),id,"LF_REVIEW","招领审核结果",input.approved()?"信息已发布":"信息审核未通过","M32");return detail(id,a);}
 @Transactional public View claim(String id,ClaimInput input,Actor a){Post p=locked(id);CampusDomainAccess.authenticated(a);if(!Set.of("student","teacher").contains(a.role())||owner(p,a))throw new BizException(ErrorCode.AUTH_FORBIDDEN);requireState(p.status(),"APPROVED");var claims=mapper.claims(id);if(claims.stream().anyMatch(c->c.claimantId().equals(a.accountId())))throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,"请勿重复申请");if(claims.stream().anyMatch(c->!Set.of("PENDING","REJECTED").contains(c.status())))throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,"已有认领人");mapper.insertClaim(new Claim(Ids.next(),id,a.accountId(),input.verificationNote().trim(),"PENDING",null,null));event(p.publisherId(),id,"LF_CLAIM","收到认领申请","请及时核验认领线索","M32");return detail(id,a);}
 @Transactional public View decide(String id,String claimId,Decision input,Actor a){Post p=locked(id);if(!owner(p,a)&&!reviewer(p,a))throw new BizException(ErrorCode.AUTH_FORBIDDEN);requireState(p.status(),"APPROVED");Claim c=claim(id,claimId);requireState(c.status(),"PENDING");if(input.approved()){if(mapper.claims(id).stream().anyMatch(x->!Set.of("PENDING","REJECTED").contains(x.status())))throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,"已有通过核验的认领人");mapper.rejectOthers(id,claimId,a.accountId());}mapper.claimStatus(c.id(),input.approved()?"APPROVED":"REJECTED",null,a.accountId());event(c.claimantId(),id,"LF_DECISION","认领核验结果",input.approved()?"核验通过，请联系发布人交接":"核验未通过","M32");return detail(id,a);}
 @Transactional public View handover(String id,String claimId,Actor a){Post p=locked(id);if(!owner(p,a))throw new BizException(ErrorCode.AUTH_FORBIDDEN);Claim c=claim(id,claimId);requireState(c.status(),"APPROVED");mapper.claimStatus(c.id(),"HANDED_OVER",LocalDateTime.now(com.campus.common.constant.CampusConstants.CAMPUS_ZONE),a.accountId());event(c.claimantId(),id,"LF_HANDOVER","交接待确认","请确认实际收到物品","M32");return detail(id,a);}
 @Transactional public View confirm(String id,String claimId,Actor a){Post p=locked(id);Claim c=claim(id,claimId);boolean owner=owner(p,a);if(!owner&&!c.claimantId().equals(a.accountId()))throw new BizException(ErrorCode.AUTH_FORBIDDEN);String first=owner?"PUBLISHER_CONFIRMED":"CLAIMANT_CONFIRMED",second=owner?"CLAIMANT_CONFIRMED":"PUBLISHER_CONFIRMED";requireState(c.status(),"HANDED_OVER",second);boolean complete=second.equals(c.status());mapper.claimStatus(c.id(),complete?"RETURNED":first,c.handedOverAt(),a.accountId());if(complete)mapper.status(id,"CLOSED",a.accountId());event(owner?c.claimantId():p.publisherId(),id,"LF_CONFIRM","归还确认",complete?"双方确认，已结案":"对方已确认，请完成您的确认","M32");return detail(id,a);}
 public boolean canRead(String id,Actor a){Post p=mapper.find(id);return p!=null&&(owner(p,a)||reviewer(p,a)||"APPROVED".equals(p.status()));}
 public boolean canAttach(String id,Actor a){Post p=mapper.find(id);return p!=null&&owner(p,a)&&"PENDING".equals(p.status());}
 private Post found(String id){Post p=mapper.find(id);if(p==null)throw new BizException(ErrorCode.BIZ_NOT_FOUND);return p;}
 private Post locked(String id){Post p=mapper.lock(id);if(p==null)throw new BizException(ErrorCode.BIZ_NOT_FOUND);return p;}
 private Claim claim(String id,String claimId){Claim c=mapper.claim(id,claimId);if(c==null)throw new BizException(ErrorCode.BIZ_NOT_FOUND);return c;}
 private boolean owner(Post p,Actor a){CampusDomainAccess.authenticated(a);return p.publisherId().equals(a.accountId());}
 private boolean reviewer(Post p,Actor a){return CampusDomainAccess.inBuilding(a,"operator",p.buildingCode());}
 private void requireState(String current,String... expected){if(!Arrays.asList(expected).contains(current))throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,"状态不允许该操作");}
 private void event(String to,String id,String template,String title,String body,String page){notify.append(new NotificationOutboxService.Event(Ids.next(),"LOSTFOUND",id,to,"IN_APP",template,Map.of("title",title,"body",body),"/p/"+page+"?id="+id));}
}
