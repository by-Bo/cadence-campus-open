package com.campus.modules.identity.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface IdentityMapper {
    record AccountAuth(String id, String accountNo, String displayName, String passwordHash,
                       boolean enabled, boolean mustChangePwd, long tokenVersion) {}
    record AccountRow(String id, String accountNo, String displayName, boolean enabled,
                      boolean mustChangePwd, long createdAt) {}
    record ProfileRow(String id, String accountNo, String displayName, String phone,
                      String email, String avatar, long createdAt) {}
    record GrantRow(String id, String accountId, String roleCode, String scopeType,
                    String scopeId, boolean overrideBooking, boolean enabled) {}
    record RoleRow(String roleCode, String roleName, String pageCodes, boolean enabled, int grantCount) {}
    record ResetRow(String id, String accountId, String requestNo, String querySecretHash,
                    String resetCodeHash, String resetTokenHash, String status, int attempts,
                    long expiresAt, long resetExpiresAt, long consumedAt, long createdAt,
                    String accountNo, String displayName) {}

    AccountAuth selectAuthByNo(@Param("accountNo") String accountNo);
    AccountAuth selectAuthById(@Param("id") String id);
    ProfileRow selectProfile(@Param("id") String id);
    List<AccountRow> selectAccounts(@Param("accountNo") String accountNo, @Param("displayName") String displayName,
                                    @Param("enabled") Boolean enabled, @Param("role") String role,
                                    @Param("offset") long offset, @Param("size") int size);
    long countAccounts(@Param("accountNo") String accountNo, @Param("displayName") String displayName,
                       @Param("enabled") Boolean enabled, @Param("role") String role);
    AccountRow selectAccount(@Param("id") String id);
    String lockAccount(@Param("id") String id);
    int insertAccount(@Param("id") String id, @Param("accountNo") String accountNo,
                      @Param("displayName") String displayName, @Param("passwordHash") String passwordHash,
                      @Param("enabled") boolean enabled, @Param("mustChange") boolean mustChange,
                      @Param("actor") String actor);
    int updateAccount(@Param("id") String id, @Param("displayName") String displayName,
                      @Param("actor") String actor);
    int updateEnabled(@Param("id") String id, @Param("enabled") boolean enabled, @Param("actor") String actor);
    int updatePassword(@Param("id") String id, @Param("passwordHash") String passwordHash,
                       @Param("mustChange") boolean mustChange, @Param("actor") String actor);
    int bumpTokenVersion(@Param("id") String id);
    int updateProfile(@Param("id") String id, @Param("phone") String phone, @Param("email") String email,
                      @Param("avatar") String avatar, @Param("actor") String actor);

    List<GrantRow> selectGrants(@Param("accountId") String accountId);
    int deleteGrants(@Param("accountId") String accountId);
    int insertGrant(@Param("id") String id, @Param("accountId") String accountId,
                    @Param("roleCode") String roleCode, @Param("scopeType") String scopeType,
                    @Param("scopeId") String scopeId, @Param("overrideBooking") boolean overrideBooking,
                    @Param("actor") String actor);
    List<RoleRow> selectRoles();
    RoleRow selectRole(@Param("code") String code);
    int updateRole(@Param("code") String code, @Param("pageCodes") String pageCodes,
                   @Param("enabled") boolean enabled, @Param("actor") String actor);

    int insertReset(@Param("id") String id, @Param("accountId") String accountId,
                    @Param("requestNo") String requestNo, @Param("secretHash") String secretHash,
                    @Param("expiresAt") long expiresAt, @Param("actor") String actor);
    ResetRow selectResetByNo(@Param("requestNo") String requestNo);
    ResetRow selectResetByTokenHash(@Param("tokenHash") String tokenHash);
    List<ResetRow> selectResets(@Param("status") String status, @Param("offset") long offset, @Param("size") int size);
    long countResets(@Param("status") String status);
    int setResetCode(@Param("id") String id, @Param("codeHash") String codeHash, @Param("actor") String actor);
    int bumpResetAttempts(@Param("id") String id);
    int setResetToken(@Param("id") String id, @Param("tokenHash") String tokenHash,
                      @Param("resetExpiresAt") long resetExpiresAt, @Param("actor") String actor);
    int consumeReset(@Param("id") String id, @Param("actor") String actor);
}
