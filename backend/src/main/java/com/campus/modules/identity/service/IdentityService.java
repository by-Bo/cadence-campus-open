package com.campus.modules.identity.service;

import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.identity.dto.IdentityRequests.*;
import com.campus.modules.identity.dto.IdentityViews.*;
import com.campus.modules.identity.dto.LoginRequest;
import com.campus.modules.identity.dto.SessionResponse;
import java.util.List;

/** Business operations of the identity package; controller-facing contract. */
public interface IdentityService {
    SessionResponse login(LoginRequest request);
    void register(RegistrationRequest request);
    SessionResponse switchRole(Actor actor, String role);
    void logout(Actor actor);
    SessionResponse me(Actor actor);
    void changePassword(Actor actor, ChangePasswordRequest request);
    ProfileView profile(Actor actor);
    ProfileView updateProfile(Actor actor, ProfileUpdateRequest request);
    List<ScopeView> myRoles(Actor actor);
    PageResult<AccountView> accounts(Actor actor, String accountNo, String displayName,
                                     Boolean enabled, String role, PageQuery query);
    AccountView createAccount(Actor actor, AccountCreateRequest request);
    java.util.Optional<AccountView> accountByNumberForAssistant(Actor actor, String accountNo);
    AccountView setOrdinaryAccountEnabledForAssistant(Actor actor, AccountView expected, boolean enabled);
    AccountView updateAccount(Actor actor, String id, AccountUpdateRequest request);
    List<RoleView> roles(Actor actor);
    RoleView updateRole(Actor actor, String code, RoleUpdateRequest request);
    PageResult<OrgView> orgs(Actor actor, String parentId, String nodeType, PageQuery query);
    OrgView createOrg(Actor actor, OrgCreateRequest request);
    OrgView updateOrg(Actor actor, String id, OrgUpdateRequest request);
    List<MemberView> members(Actor actor, String orgId);
    MemberView addMember(Actor actor, String orgId, MemberRequest request);
    void removeMember(Actor actor, String orgId, String accountId);
    ResetApplyView applyReset(ResetApplyRequest request);
    ResetProgressView resetProgress(String requestNo, String querySecret);
    ResetAdminView approveReset(Actor actor, String requestNo);
    PageResult<ResetAdminView> resetRequests(Actor actor, String status, PageQuery query);
    ResetVerifyView verifyReset(String requestNo, ResetVerifyRequest request);
    void confirmReset(ResetConfirmRequest request);
    void bootstrap(BootstrapRequest request);
}
