package com.campus.modules.identity.dto;

import java.util.List;

/** Read models shared by mobile and admin identity endpoints. */
public final class IdentityViews {
    private IdentityViews() {}

    public record ScopeView(String type, String id) {}
    public record AccountView(String id, String accountNo, String displayName, boolean enabled,
                              boolean mustChangePassword, long createdAt, List<String> roles,
                              List<ScopeView> scopes) {}
    public record ProfileView(String accountId, String accountNo, String displayName, String phone,
                              String email, String avatar, List<String> roles, List<ScopeView> scopes) {}
    public record RoleView(String roleCode, String roleName, boolean enabled, int grantCount,
                           List<String> pages, boolean overrideBooking) {}
    public record GrantView(String role, String scopeType, String scopeId, boolean overrideBooking) {}
    public record OrgView(String id, String orgCode, String orgName, String nodeType, String parentId,
                          boolean enabled, int memberCount, String counselor) {}
    public record MemberView(String accountId, String accountNo, String displayName, String memberRole) {}
    public record ResetProgressView(String requestNo, String status, long expiresAt, int attemptsLeft,
                                    boolean codeIssued) {}
    public record ResetApplyView(String requestNo, long expiresAt, String status) {}
    public record ResetVerifyView(String resetToken, long expiresAt) {}
    public record ResetAdminView(String requestNo, String accountNo, String displayName, String status,
                                 long createdAt, long expiresAt, int attempts) {}
}
