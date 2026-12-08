package com.campus.modules.identity.service;
import java.util.List;
import com.campus.framework.security.AuthContext.Actor;
public interface IdentityReadService {
    AccountSummary account(String accountId, Actor actor);
    List<AccountSummary> members(String orgId, Actor actor);
    record AccountSummary(String id, String accountNo, String name, boolean enabled) {}
}
