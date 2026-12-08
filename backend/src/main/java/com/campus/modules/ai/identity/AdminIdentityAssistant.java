package com.campus.modules.ai.identity;

import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import com.campus.common.util.Ids;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.framework.security.PasswordHasher;
import com.campus.modules.identity.dto.IdentityRequests.AccountCreateRequest;
import com.campus.modules.identity.dto.IdentityViews.AccountView;
import com.campus.modules.identity.service.IdentityService;
import java.security.SecureRandom;
import java.util.*;
import org.springframework.stereotype.Service;

@Service
public class AdminIdentityAssistant {
    public record Preview(String operation,String mode,String ticket,long expiresAt,
                          String accountNo,String displayName,List<String> roles,Boolean enabled,String message) {}
    public record Execution(String operation,String accountNo,String displayName,boolean enabled,String initialPassword,String message) {}
    private record Pending(String owner,String session,AdminAccountIntent.Command command,AccountView account,long expiresAt) {}
    private final Map<String,Pending> pending = new HashMap<>();
    private final SecureRandom random=new SecureRandom();
    private final IdentityService identity;
    private final AdminIntentModel model;
    public AdminIdentityAssistant(IdentityService identity,AdminIntentModel model){this.identity=identity;this.model=model;}

    private static void requireAdmin(Actor a){
        if(a==null||a.accountId()==null||a.sessionId()==null||!"admin".equals(a.role())||a.scopes().stream().noneMatch(s->"ALL".equals(s.type())&&"*".equals(s.id())))
            throw new BizException(ErrorCode.AUTH_FORBIDDEN);
        a.requirePermission("identity:admin");a.requirePermission("identity:read");a.requirePermission("identity:write");
    }
    public Preview preview(Actor a,String text){
        requireAdmin(a);
        String session=PasswordHasher.sha256(a.sessionId());
        synchronized(pending){
            pending.entrySet().removeIf(e->e.getValue().expiresAt()<=System.currentTimeMillis()||
                    (e.getValue().owner().equals(a.accountId())&&e.getValue().session().equals(session)));
        }
        var c=AdminAccountIntent.parse(text);
        var found=identity.accountByNumberForAssistant(a,c.accountNo());
        AccountView account=found.orElse(null);
        List<String> roles;String name;Boolean enabled;
        switch(c.action()){
            case CREATE -> {if(found.isPresent())throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,"账号编号已存在");roles=List.of(c.role());name=c.name();enabled=true;}
            case QUERY -> {if(account==null)throw new BizException(ErrorCode.BIZ_NOT_FOUND,"未找到该账号");roles=account.roles();name=account.displayName();enabled=account.enabled();}
            case ENABLE, DISABLE -> {
                if(account==null)throw new BizException(ErrorCode.BIZ_NOT_FOUND,"未找到该账号");
                if(a.accountId().equals(account.id())||"admin-01".equals(account.id())||account.roles().isEmpty()||!Set.of("student","teacher").containsAll(account.roles())||account.scopes().stream().anyMatch(scope->"ALL".equals(scope.type())))
                    throw new BizException(ErrorCode.AUTH_FORBIDDEN,"AI 仅允许启用或停用普通师生账号");
                boolean targetEnabled = c.action() == AdminAccountIntent.Action.ENABLE;
                if (account.enabled() == targetEnabled)
                    throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, targetEnabled ? "该账号已经启用" : "该账号已经停用");
                roles=account.roles();name=account.displayName();enabled=account.enabled();
            }
            default -> throw new IllegalStateException();
        }
        String mode=model.classify(c);
        if(c.action()==AdminAccountIntent.Action.QUERY)return new Preview("QUERY",mode,null,0,account.accountNo(),name,roles,enabled,"查询成功，未修改数据");
        long expiry=System.currentTimeMillis()+120_000;
        String ticket=Ids.next();
        synchronized(pending){
            pending.entrySet().removeIf(e->e.getValue().expiresAt()<=System.currentTimeMillis());
            // A new preview replaces earlier pending commands for this same session.
            pending.entrySet().removeIf(e->e.getValue().owner().equals(a.accountId())&&e.getValue().session().equals(session));
            if(pending.size()>=256)throw new BizException(ErrorCode.SYS_UNAVAILABLE_DEPENDENCY,"待确认操作过多，请稍后重试");
            pending.put(ticket,new Pending(a.accountId(),session,c,account,expiry));
        }
        String message = switch (c.action()) {
            case CREATE -> "确认后创建普通师生账号，范围为本人，首次登录须修改随机初始密码。";
            case ENABLE -> "确认后恢复账号登录，沿用原有身份和数据权限。";
            case DISABLE -> "确认后停用账号并撤销会话，保留历史业务记录。";
            case QUERY -> throw new IllegalStateException("Query requires no confirmation");
        };
        return new Preview(c.action().name(),mode,ticket,expiry,account==null?c.accountNo():account.accountNo(),name,roles,enabled,message);
    }
    public void cancel(Actor a,String ticket){
        requireAdmin(a);
        synchronized(pending){
            Pending p=pending.get(ticket);
            if(p==null)return;
            if(!p.owner().equals(a.accountId())||!p.session().equals(PasswordHasher.sha256(a.sessionId())))
                throw new BizException(ErrorCode.AUTH_FORBIDDEN);
            pending.remove(ticket);
        }
    }
    public Execution confirm(Actor a,String ticket,boolean confirmed){
        requireAdmin(a);
        if(!confirmed||ticket==null||ticket.length()>64)throw new BizException(ErrorCode.PARAM_INVALID,"请明确确认本次操作");
        Pending p;
        synchronized(pending){
            p=pending.get(ticket);
            if(p==null||p.expiresAt()<=System.currentTimeMillis())throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,"操作已失效，请重新预览");
            if(!p.owner().equals(a.accountId())||!p.session().equals(PasswordHasher.sha256(a.sessionId())))throw new BizException(ErrorCode.AUTH_FORBIDDEN);
            pending.remove(ticket);
        }
        if(p.command().action()==AdminAccountIntent.Action.CREATE){
            var c=p.command();byte[] bytes=new byte[18];random.nextBytes(bytes);
            String password="Cc!2"+Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            AccountView row=identity.createAccount(a,new AccountCreateRequest(c.accountNo(),c.name(),password,List.of(c.role()),"SELF",null));
            return new Execution("CREATE",row.accountNo(),row.displayName(),row.enabled(),password,"账号已创建；初始密码仅本次显示，请安全交给本人。");
        }
        boolean enable = p.command().action() == AdminAccountIntent.Action.ENABLE;
        AccountView row = identity.setOrdinaryAccountEnabledForAssistant(a, p.account(), enable);
        String message = enable ? "账号已恢复，可使用原有凭据重新登录。" : "账号已逻辑停用，历史业务保留，登录会话已撤销。";
        return new Execution(p.command().action().name(),row.accountNo(),row.displayName(),row.enabled(),null,message);
    }
}
