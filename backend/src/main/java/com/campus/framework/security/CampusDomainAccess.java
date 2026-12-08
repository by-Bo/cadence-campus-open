package com.campus.framework.security;
import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext.Actor;
import java.util.List;
/** Scope helpers shared by the newly integrated campus operations domains. */
public final class CampusDomainAccess {
 private CampusDomainAccess(){}
 public static void authenticated(Actor a){if(a==null||a.accountId()==null||a.accountId().isBlank())throw new BizException(ErrorCode.AUTH_UNAUTHORIZED);}
 public static boolean all(Actor a){return a!=null&&a.scopes().stream().anyMatch(s->"ALL".equals(s.type())&&"*".equals(s.id()));}
 public static boolean isManager(Actor a,String role){return a!=null&&(("admin".equals(a.role())&&all(a))||role.equals(a.role()));}
 public static List<String> buildings(Actor a,String role){authenticated(a);if(!isManager(a,role))throw new BizException(ErrorCode.AUTH_FORBIDDEN);if(all(a))return null;var b=a.scopes().stream().filter(s->"BUILDING".equals(s.type())).map(AuthContext.Scope::id).distinct().toList();if(b.isEmpty())throw new BizException(ErrorCode.AUTH_FORBIDDEN,"当前角色未授予楼栋范围");return b;}
 public static boolean inBuilding(Actor a,String role,String building){return isManager(a,role)&&(all(a)||building!=null&&a.scopes().stream().anyMatch(s->"BUILDING".equals(s.type())&&building.equals(s.id())));}
}
