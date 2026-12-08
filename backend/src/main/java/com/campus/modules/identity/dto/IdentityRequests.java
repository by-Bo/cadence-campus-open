package com.campus.modules.identity.dto;

import java.util.List;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Write models for identity administration and self-service. */
public final class IdentityRequests {
    private IdentityRequests() {}

    public record RegistrationRequest(
            @NotBlank @Pattern(regexp = "[a-zA-Z][a-zA-Z0-9_-]{3,31}") String accountNo,
            @NotBlank @Size(max = 40) String displayName,
            @NotBlank @Size(min = 8, max = 128) String password) {}
    public record ChangePasswordRequest(String currentPassword, String newPassword) {}
    public record ProfileUpdateRequest(String phone, String email, String avatar) {}
    public record AccountCreateRequest(String accountNo, String displayName, String initialPassword,
                                       List<String> roles, String scopeType, String scopeId) {}
    public record AccountUpdateRequest(String displayName, Boolean enabled, List<String> roles,
                                       String scopeType, String scopeId) {}
    public record GrantRequest(String role, String scopeType, String scopeId, Boolean overrideBooking) {}
    public record RoleUpdateRequest(List<String> pages, Boolean enabled) {}
    public record OrgCreateRequest(String orgCode, String orgName, String nodeType, String parentId) {}
    public record OrgUpdateRequest(String orgName, Boolean enabled) {}
    public record MemberRequest(String accountId, String memberRole) {}
    public record ResetApplyRequest(String accountNo, String querySecret) {}
    public record ResetVerifyRequest(String querySecret, String code) {}
    public record ResetConfirmRequest(String resetToken, String newPassword) {}
    public record BootstrapRequest(String secret, String password) {}
}
