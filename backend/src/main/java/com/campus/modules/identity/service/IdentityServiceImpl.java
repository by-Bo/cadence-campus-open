package com.campus.modules.identity.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.exception.BizException;
import com.campus.common.util.Ids;
import com.campus.framework.security.AuthContext;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.framework.security.PasswordHasher;
import com.campus.framework.security.PermissionCatalog;
import com.campus.framework.security.SessionData;
import com.campus.framework.security.SessionService;
import com.campus.framework.security.SessionState;
import com.campus.framework.security.SessionStateProvider;
import com.campus.modules.identity.dto.IdentityRequests;
import com.campus.modules.identity.dto.IdentityRequests.*;
import com.campus.modules.identity.dto.IdentityViews;
import com.campus.modules.identity.dto.IdentityViews.*;
import com.campus.modules.identity.dto.LoginRequest;
import com.campus.modules.identity.dto.SessionResponse;
import com.campus.modules.identity.mapper.IdentityMapper;
import com.campus.modules.identity.mapper.IdentityMapper.AccountAuth;
import com.campus.modules.identity.mapper.IdentityMapper.GrantRow;
import com.campus.modules.identity.mapper.IdentityMapper.ResetRow;
import com.campus.modules.identity.mapper.OrgMapper;
import com.campus.modules.system.service.AuditService;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class IdentityServiceImpl implements IdentityService, IdentityReadService, SessionStateProvider {
    private static final int MAX_ATTEMPTS = 5;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final IdentityMapper accounts;
    private final OrgMapper orgs;
    private final SessionService sessions;
    private final AuditService audit;
    private final AuthContext authContext;
    private final RegistrationCohort registrationCohort;
    private final String bootstrapToken;

    public IdentityServiceImpl(IdentityMapper accounts, OrgMapper orgs, SessionService sessions,
                               AuditService audit, AuthContext authContext, RegistrationCohort registrationCohort,
                               @Value("${campus.bootstrap.token:}") String bootstrapToken) {
        this.accounts = accounts;
        this.orgs = orgs;
        this.sessions = sessions;
        this.audit = audit;
        this.authContext = authContext;
        this.registrationCohort = registrationCohort;
        this.bootstrapToken = bootstrapToken;
    }

    // ------------------------------------------------------------------ session

    @Override
    public SessionState state(String accountId, String activeRole) {
        AccountAuth account = accounts.selectAuthById(accountId);
        if (account == null) {
            return new SessionState(false, -1, true, "NONE", List.of(), List.of(), Set.of());
        }
        List<GrantRow> grants = accounts.selectGrants(accountId);
        List<String> roles = grants.stream().map(GrantRow::roleCode).distinct().toList();
        String role = roles.contains(activeRole) ? activeRole : (roles.isEmpty() ? "NONE" : roles.get(0));
        List<AuthContext.Scope> scopes = grants.stream().filter(grant -> grant.roleCode().equals(role))
                .map(grant -> new AuthContext.Scope(grant.scopeType(), grant.scopeId())).toList();
        Set<String> permissions = new LinkedHashSet<>(PermissionCatalog.forRole(role));
        var roleRow = accounts.selectRole(role);
        if (roleRow != null && roleRow.pageCodes() != null && !roleRow.pageCodes().isBlank()) {
            Arrays.stream(roleRow.pageCodes().split(","))
                    .map(String::trim).filter(code -> !code.isEmpty())
                    .forEach(code -> permissions.add("page:" + code));
        }
        return new SessionState(account.enabled(), account.tokenVersion(), account.mustChangePwd(),
                role, roles, scopes, Set.copyOf(permissions));
    }

    @Override
    public SessionResponse login(LoginRequest request) {
        AccountAuth account = accounts.selectAuthByNo(request.accountNo());
        long started = System.currentTimeMillis();
        if (account == null || !account.enabled() || account.passwordHash() == null
                || !PasswordHasher.matches(request.password(), account.passwordHash())) {
            audit.record(account == null ? null : account.id(), null, "identity", "LOGIN",
                    request.accountNo(), "FAILURE", null, null, System.currentTimeMillis() - started);
            throw new BizException(ErrorCode.AUTH_UNAUTHORIZED, "账号或密码不正确");
        }
        SessionState state = state(account.id(), request.role());
        if (state.roles().isEmpty() || (request.role() != null && !request.role().isBlank() && !state.roles().contains(request.role()))) {
            throw new BizException(ErrorCode.AUTH_FORBIDDEN, "账号未获得所选身份授权");
        }
        SessionData session = sessions.issue(account.id(), state.role(), state.scopes(),
                state.permissions(), state.mustChangePassword(), account.tokenVersion());
        audit.record(account.id(), state.role(), "identity", "LOGIN", account.id(), "SUCCESS",
                null, null, System.currentTimeMillis() - started);
        return response(session, account, state, true);
    }

    @Override
    public SessionResponse switchRole(Actor actor, String role) {
        SessionState state = state(actor.accountId(), role);
        if (!state.roles().contains(role)) throw new BizException(ErrorCode.AUTH_FORBIDDEN, "角色未授予当前账号");
        sessions.delete(actor.sessionId());
        SessionData session = sessions.issue(actor.accountId(), role, state.scopes(), state.permissions(),
                state.mustChangePassword(), state.tokenVersion());
        audit.record(actor.accountId(), role, "identity", "SWITCH_ROLE", role, "SUCCESS");
        return response(session, accounts.selectAuthById(actor.accountId()), state, true);
    }

    @Override
    public void logout(Actor actor) {
        sessions.delete(actor.sessionId());
        audit.record(actor.accountId(), actor.role(), "identity", "LOGOUT", actor.accountId(), "SUCCESS");
    }

    @Override
    public SessionResponse me(Actor actor) {
        SessionState state = state(actor.accountId(), actor.role());
        var account = accounts.selectAuthById(actor.accountId());
        return new SessionResponse(null, 0, actor.accountId(), account == null ? null : account.displayName(),
                state.role(), state.roles(), state.mustChangePassword(), state.permissions().stream().toList());
    }

    private SessionResponse response(SessionData session, AccountAuth account, SessionState state, boolean token) {
        return new SessionResponse(token ? session.token() : null, session.expiresAt(), account.id(),
                account.displayName(), state.role(), state.roles(), state.mustChangePassword(),
                state.permissions().stream().toList());
    }

    private List<ScopeView> scopeViews(List<AuthContext.Scope> scopes) {
        return scopes.stream().map(scope -> new ScopeView(scope.type(), scope.id())).toList();
    }

    // -------------------------------------------------------------- self service

    @Override
    @Transactional
    public void register(RegistrationRequest request) {
        String accountNo = request.accountNo().toLowerCase(Locale.ROOT);
        String displayName = request.displayName().strip();
        if (displayName.isBlank()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "请输入姓名或昵称");
        }
        var studentRole = accounts.selectRole("student");
        if (studentRole == null || !studentRole.enabled()) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "学生账号暂不可注册");
        }
        if (accounts.selectAuthByNo(accountNo) != null) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "账号已存在，请换一个用户名");
        }
        String id = Ids.next();
        try {
            accounts.insertAccount(id, accountNo, displayName, PasswordHasher.hash(request.password()), true, false, id);
        } catch (DuplicateKeyException conflict) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "账号已存在，请换一个用户名");
        }
        accounts.insertGrant(Ids.next(), id, "student", "SELF", id, false, id);
        registrationCohort.attach(id);
        audit.record(id, "student", "identity", "SELF_REGISTER", id, "SUCCESS");
    }

    @Override
    @Transactional
    public void changePassword(Actor actor, ChangePasswordRequest request) {
        AccountAuth account = accounts.selectAuthById(actor.accountId());
        if (account == null || !PasswordHasher.matches(request.currentPassword(), account.passwordHash())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "当前密码不正确");
        }
        if (request.newPassword() == null || request.newPassword().length() < 8) {
            throw new BizException(ErrorCode.PARAM_INVALID, "新密码至少 8 位");
        }
        if (PasswordHasher.matches(request.newPassword(), account.passwordHash())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "新密码不能与当前密码相同");
        }
        accounts.updatePassword(actor.accountId(), PasswordHasher.hash(request.newPassword()), false, actor.accountId());
        sessions.deleteAll(actor.accountId());
        audit.record(actor.accountId(), actor.role(), "identity", "PASSWORD_CHANGE", actor.accountId(), "SUCCESS");
    }

    @Override
    public ProfileView profile(Actor actor) {
        var row = accounts.selectProfile(actor.accountId());
        if (row == null) throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        SessionState state = state(actor.accountId(), actor.role());
        return new ProfileView(row.id(), row.accountNo(), row.displayName(), row.phone(), row.email(),
                row.avatar(), state.roles(), scopeViews(state.scopes()));
    }

    @Override
    @Transactional
    public ProfileView updateProfile(Actor actor, ProfileUpdateRequest request) {
        accounts.updateProfile(actor.accountId(), request.phone(), request.email(), request.avatar(), actor.accountId());
        audit.record(actor.accountId(), actor.role(), "identity", "PROFILE_UPDATE", actor.accountId(), "SUCCESS");
        return profile(actor);
    }

    @Override
    public List<ScopeView> myRoles(Actor actor) {
        return scopeViews(state(actor.accountId(), actor.role()).scopes());
    }

    // ----------------------------------------------------------- read contracts

    @Override
    public AccountSummary account(String accountId, Actor actor) {
        if (actor == null) throw new BizException(ErrorCode.AUTH_UNAUTHORIZED);
        if (!actor.accountId().equals(accountId)) require(actor, "identity:read");
        AccountAuth account = accounts.selectAuthById(accountId);
        if (account == null) throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        return new AccountSummary(account.id(), account.accountNo(), account.displayName(), account.enabled());
    }

    @Override
    public List<AccountSummary> members(String orgId, Actor actor) {
        require(actor, "identity:read");
        return orgs.selectMembers(orgId).stream()
                .map(member -> new AccountSummary(member.accountId(), member.accountNo(),
                        member.displayName(), true)).toList();
    }

    // ------------------------------------------------------- administration

    @Override
    public PageResult<AccountView> accounts(Actor actor, String accountNo, String displayName,
                                            Boolean enabled, String role, PageQuery query) {
        require(actor, "identity:read");
        long total = accounts.countAccounts(accountNo, displayName, enabled, role);
        var rows = accounts.selectAccounts(accountNo, displayName, enabled, role, query.offset(), query.size());
        return PageResult.of(rows.stream().map(this::accountView).toList(), total, query);
    }

    private AccountView accountView(IdentityMapper.AccountRow row) {
        List<GrantRow> grants = accounts.selectGrants(row.id());
        Map<String, List<ScopeView>> grouped = new LinkedHashMap<>();
        for (GrantRow grant : grants) {
            grouped.computeIfAbsent(grant.roleCode(), key -> new ArrayList<>())
                    .add(new ScopeView(grant.scopeType(), grant.scopeId()));
        }
        List<String> roles = List.copyOf(grouped.keySet());
        List<ScopeView> scopes = grouped.values().stream().flatMap(List::stream).toList();
        return new AccountView(row.id(), row.accountNo(), row.displayName(), row.enabled(),
                row.mustChangePwd(), row.createdAt(), roles, scopes);
    }

    @Override
    @Transactional
    public AccountView createAccount(Actor actor, AccountCreateRequest request) {
        require(actor, "identity:write");
        if (isBlank(request.accountNo()) || isBlank(request.displayName())
                || isBlank(request.initialPassword()) || request.initialPassword().length() < 8) {
            throw new BizException(ErrorCode.PARAM_INVALID, "账号编号、姓名和至少 8 位的初始密码必填");
        }
        if (accounts.selectAuthByNo(request.accountNo()) != null) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "账号编号已存在");
        }
        List<String> roles = request.roles() == null ? List.of() : request.roles();
        if (roles.isEmpty()) throw new BizException(ErrorCode.PARAM_INVALID, "至少授予一个角色");
        for (String role : roles) {
            if (accounts.selectRole(role) == null) throw new BizException(ErrorCode.PARAM_INVALID, "角色不存在：" + role);
        }
        String id = Ids.next();
        accounts.insertAccount(id, request.accountNo(), request.displayName(),
                PasswordHasher.hash(request.initialPassword()), true, true, actor.accountId());
        String scopeType = isBlank(request.scopeType()) ? "SELF" : request.scopeType();
        String scopeId = isBlank(request.scopeId()) ? id : request.scopeId();
        for (String role : roles) {
            accounts.insertGrant(Ids.next(), id, role, scopeType, scopeId, false, actor.accountId());
        }
        audit.record(actor.accountId(), actor.role(), "identity", "ACCOUNT_CREATE", id, "SUCCESS");
        return accountView(accounts.selectAccount(id));
    }

    private void requireAssistantAdmin(Actor actor) {
        require(actor, "identity:admin");
        require(actor, "identity:write");
        require(actor, "identity:read");
        if (!"admin".equals(actor.role()) || actor.scopes().stream().noneMatch(scope -> "ALL".equals(scope.type()) && "*".equals(scope.id())))
            throw new BizException(ErrorCode.AUTH_FORBIDDEN);
    }

    @Override
    public java.util.Optional<AccountView> accountByNumberForAssistant(Actor actor, String accountNo) {
        requireAssistantAdmin(actor);
        var found = accounts.selectAuthByNo(accountNo);
        if (found == null) return java.util.Optional.empty();
        var row = accounts.selectAccount(found.id());
        return row == null ? java.util.Optional.empty() : java.util.Optional.of(accountView(row));
    }

    /** Lock and revalidate the account against the confirmed preview. */
    @Override
    @Transactional
    public AccountView setOrdinaryAccountEnabledForAssistant(Actor actor, AccountView expected, boolean enabled) {
        requireAssistantAdmin(actor);
        if (expected == null || accounts.lockAccount(expected.id()) == null)
            throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        var current = accountView(accounts.selectAccount(expected.id()));
        if (!current.equals(expected)) throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "账号状态已变化，请重新预览");
        if (actor.accountId().equals(current.id()) || "admin-01".equals(current.id()) || current.roles().isEmpty()
                || !java.util.Set.of("student", "teacher").containsAll(current.roles()) || current.scopes().stream().anyMatch(scope -> "ALL".equals(scope.type())))
            throw new BizException(ErrorCode.AUTH_FORBIDDEN, "AI 仅允许启用或停用普通师生账号");
        if (current.enabled() == enabled)
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, enabled ? "该账号已启用" : "该账号已停用");
        accounts.updateEnabled(current.id(), enabled, actor.accountId());
        accounts.bumpTokenVersion(current.id());
        sessions.deleteAll(current.id());
        audit.record(actor.accountId(), actor.role(), "identity", enabled ? "AI_ACCOUNT_ENABLE" : "AI_ACCOUNT_DISABLE", current.id(), "SUCCESS");
        return accountView(accounts.selectAccount(current.id()));
    }

    @Override
    @Transactional
    public AccountView updateAccount(Actor actor, String id, AccountUpdateRequest request) {
        require(actor, "identity:write");
        if (accounts.lockAccount(id) == null) throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        if (!isBlank(request.displayName())) accounts.updateAccount(id, request.displayName(), actor.accountId());
        if (request.enabled() != null && !request.enabled()) {
            accounts.updateEnabled(id, false, actor.accountId());
            accounts.bumpTokenVersion(id);
            sessions.deleteAll(id);
        } else if (request.enabled() != null) {
            accounts.updateEnabled(id, true, actor.accountId());
        }
        if (request.roles() != null) {
            if (request.roles().isEmpty()) throw new BizException(ErrorCode.PARAM_INVALID, "至少保留一个角色");
            for (String role : request.roles()) {
                if (accounts.selectRole(role) == null) throw new BizException(ErrorCode.PARAM_INVALID, "角色不存在：" + role);
            }
            accounts.deleteGrants(id);
            String scopeType = isBlank(request.scopeType()) ? "SELF" : request.scopeType();
            String scopeId = isBlank(request.scopeId()) ? id : request.scopeId();
            for (String role : request.roles()) {
                accounts.insertGrant(Ids.next(), id, role, scopeType, scopeId, false, actor.accountId());
            }
            sessions.deleteAll(id);
        }
        audit.record(actor.accountId(), actor.role(), "identity", "ACCOUNT_UPDATE", id, "SUCCESS");
        return accountView(accounts.selectAccount(id));
    }

    @Override
    public List<RoleView> roles(Actor actor) {
        require(actor, "identity:read");
        return accounts.selectRoles().stream().map(role -> new RoleView(role.roleCode(), role.roleName(),
                role.enabled(), role.grantCount(),
                role.pageCodes() == null ? List.of() : Arrays.stream(role.pageCodes().split(","))
                        .map(String::trim).filter(code -> !code.isEmpty()).toList(),
                role.roleCode().equals("admin"))).toList();
    }

    @Override
    @Transactional
    public RoleView updateRole(Actor actor, String code, RoleUpdateRequest request) {
        require(actor, "identity:write");
        if (accounts.selectRole(code) == null) throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        if ("admin".equals(code) && Boolean.FALSE.equals(request.enabled())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "系统管理员角色不能停用");
        }
        String pages = request.pages() == null ? null : String.join(",", request.pages());
        accounts.updateRole(code, pages, request.enabled() == null || request.enabled(), actor.accountId());
        audit.record(actor.accountId(), actor.role(), "identity", "ROLE_UPDATE", code, "SUCCESS");
        return roles(actor).stream().filter(role -> role.roleCode().equals(code)).findFirst().orElseThrow();
    }

    @Override
    public PageResult<OrgView> orgs(Actor actor, String parentId, String nodeType, PageQuery query) {
        require(actor, "identity:read");
        long total = orgs.countOrgs(parentId, nodeType);
        var rows = orgs.selectOrgs(parentId, nodeType, query.offset(), query.size());
        return PageResult.of(rows.stream().map(this::orgView).toList(), total, query);
    }

    private OrgView orgView(OrgMapper.OrgRow row) {
        String counselor = orgs.selectMembers(row.id()).stream()
                .filter(member -> "counselor".equals(member.memberRole()))
                .map(OrgMapper.MemberRow::displayName).findFirst().orElse(null);
        return new OrgView(row.id(), row.orgCode(), row.orgName(), row.nodeType(), row.parentId(),
                row.enabled(), row.memberCount(), counselor);
    }

    @Override
    @Transactional
    public OrgView createOrg(Actor actor, OrgCreateRequest request) {
        require(actor, "identity:write");
        if (isBlank(request.orgCode()) || isBlank(request.orgName()) || isBlank(request.nodeType())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "组织编码、名称和类型必填");
        }
        if (orgs.selectAllOrgs().stream().anyMatch(org -> org.orgCode().equals(request.orgCode()))) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "组织编码已存在");
        }
        String id = Ids.next();
        orgs.insertOrg(id, request.orgCode(), request.orgName(), request.nodeType(), request.parentId(), actor.accountId());
        audit.record(actor.accountId(), actor.role(), "identity", "ORG_CREATE", id, "SUCCESS");
        return orgView(orgs.selectOrg(id));
    }

    @Override
    @Transactional
    public OrgView updateOrg(Actor actor, String id, OrgUpdateRequest request) {
        require(actor, "identity:write");
        OrgMapper.OrgRow row = orgs.selectOrg(id);
        if (row == null) throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        orgs.updateOrg(id, isBlank(request.orgName()) ? row.orgName() : request.orgName(),
                request.enabled() == null || request.enabled(), actor.accountId());
        audit.record(actor.accountId(), actor.role(), "identity", "ORG_UPDATE", id, "SUCCESS");
        return orgView(orgs.selectOrg(id));
    }

    @Override
    public List<MemberView> members(Actor actor, String orgId) {
        require(actor, "identity:read");
        return orgs.selectMembers(orgId).stream()
                .map(member -> new MemberView(member.accountId(), member.accountNo(),
                        member.displayName(), member.memberRole())).toList();
    }

    @Override
    @Transactional
    public MemberView addMember(Actor actor, String orgId, IdentityRequests.MemberRequest request) {
        require(actor, "identity:write");
        if (orgs.selectOrg(orgId) == null || accounts.selectAuthById(request.accountId()) == null) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        }
        orgs.insertMember(Ids.next(), request.accountId(), orgId,
                isBlank(request.memberRole()) ? "student" : request.memberRole(), actor.accountId());
        audit.record(actor.accountId(), actor.role(), "identity", "ORG_MEMBER_ADD", orgId, "SUCCESS");
        return members(actor, orgId).stream()
                .filter(member -> member.accountId().equals(request.accountId())).findFirst().orElseThrow();
    }

    @Override
    @Transactional
    public void removeMember(Actor actor, String orgId, String accountId) {
        require(actor, "identity:write");
        String id = orgs.findMemberId(accountId, orgId);
        if (id == null) throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        orgs.deleteMember(id);
        audit.record(actor.accountId(), actor.role(), "identity", "ORG_MEMBER_REMOVE", orgId, "SUCCESS");
    }

    // ---------------------------------------------------------- password reset

    @Override
    @Transactional
    public ResetApplyView applyReset(ResetApplyRequest request) {
        AccountAuth account = accounts.selectAuthByNo(request.accountNo());
        if (account == null || !account.enabled() || isBlank(request.querySecret())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "账号不存在或核验信息不正确");
        }
        String requestNo = "PR" + java.time.LocalDate.now(java.time.ZoneId.of("Asia/Shanghai"))
                .format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd"))
                + java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        long expiresAt = System.currentTimeMillis() + 24 * 3600_000L;
        accounts.insertReset(Ids.next(), account.id(), requestNo,
                PasswordHasher.sha256(request.querySecret() + ":" + requestNo), expiresAt, account.id());
        audit.record(account.id(), "ANONYMOUS", "identity", "PWD_RESET_APPLY", requestNo, "APPLIED");
        return new ResetApplyView(requestNo, expiresAt, "APPLIED");
    }

    @Override
    public ResetProgressView resetProgress(String requestNo, String querySecret) {
        ResetRow row = resetRow(requestNo);
        checkSecret(row, querySecret);
        if (row.attempts() >= MAX_ATTEMPTS) throw new BizException(ErrorCode.AUTH_RATE_LIMIT);
        return new ResetProgressView(row.requestNo(), row.status(), row.expiresAt(),
                Math.max(0, MAX_ATTEMPTS - row.attempts()), row.resetCodeHash() != null);
    }

    @Override
    @Transactional
    public ResetAdminView approveReset(Actor actor, String requestNo) {
        require(actor, "identity:write");
        ResetRow row = resetRow(requestNo);
        if ("CONSUMED".equals(row.status())) throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "该申请已完成");
        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        accounts.setResetCode(row.id(), PasswordHasher.sha256(code + ":" + requestNo), actor.accountId());
        audit.record(actor.accountId(), actor.role(), "identity", "PWD_RESET_APPROVE", requestNo, "REVIEWED");
        return new ResetAdminView(row.requestNo(), row.accountNo(), row.displayName(), "REVIEWED",
                row.createdAt(), row.expiresAt(), row.attempts());
    }

    @Override
    public PageResult<ResetAdminView> resetRequests(Actor actor, String status, PageQuery query) {
        require(actor, "identity:read");
        long total = accounts.countResets(status);
        var rows = accounts.selectResets(status, query.offset(), query.size()).stream()
                .map(row -> new ResetAdminView(row.requestNo(), row.accountNo(), row.displayName(),
                        row.status(), row.createdAt(), row.expiresAt(), row.attempts())).toList();
        return PageResult.of(rows, total, query);
    }

    @Override
    public ResetVerifyView verifyReset(String requestNo, ResetVerifyRequest request) {
        ResetRow row = resetRow(requestNo);
        checkSecret(row, request.querySecret());
        if (row.attempts() >= MAX_ATTEMPTS) throw new BizException(ErrorCode.AUTH_RATE_LIMIT);
        if (row.expiresAt() <= System.currentTimeMillis()) throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "申请已过期");
        if (row.resetCodeHash() == null || !PasswordHasher.sha256(request.code() + ":" + requestNo).equals(row.resetCodeHash())) {
            accounts.bumpResetAttempts(row.id());
            throw new BizException(ErrorCode.AUTH_FORBIDDEN, "核验码不正确");
        }
        String token = java.util.UUID.randomUUID().toString().replace("-", "")
                + java.util.UUID.randomUUID().toString().replace("-", "");
        long expiresAt = System.currentTimeMillis() + 15 * 60_000L;
        accounts.setResetToken(row.id(), PasswordHasher.sha256(token), expiresAt, row.accountId());
        audit.record(row.accountId(), "ANONYMOUS", "identity", "PWD_RESET_VERIFY", requestNo, "VERIFIED");
        return new ResetVerifyView(token, expiresAt);
    }

    @Override
    @Transactional
    public void confirmReset(ResetConfirmRequest request) {
        if (isBlank(request.resetToken()) || request.newPassword() == null || request.newPassword().length() < 8) {
            throw new BizException(ErrorCode.PARAM_INVALID, "重置令牌或新密码不正确");
        }
        ResetRow row = accounts.selectResetByTokenHash(PasswordHasher.sha256(request.resetToken()));
        if (row == null || !"VERIFIED".equals(row.status()) || row.resetExpiresAt() <= System.currentTimeMillis()) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "重置令牌无效或已过期");
        }
        accounts.updatePassword(row.accountId(), PasswordHasher.hash(request.newPassword()), false, row.accountId());
        accounts.consumeReset(row.id(), row.accountId());
        sessions.deleteAll(row.accountId());
        audit.record(row.accountId(), "ANONYMOUS", "identity", "PWD_RESET_CONFIRM", row.requestNo(), "CONSUMED");
    }

    @Override
    @Transactional
    public void bootstrap(BootstrapRequest request) {
        if (isBlank(bootstrapToken) || !bootstrapToken.equals(request.secret())) {
            throw new BizException(ErrorCode.AUTH_UNAUTHORIZED, "初始化令牌不正确");
        }
        if (request.password() == null || request.password().length() < 8) {
            throw new BizException(ErrorCode.PARAM_INVALID, "初始密码至少 8 位");
        }
        AccountAuth admin = accounts.selectAuthById("admin-01");
        if (admin == null) throw new BizException(ErrorCode.BIZ_NOT_FOUND, "演示管理员账号不存在");
        if (admin.enabled() && admin.passwordHash() != null && !admin.mustChangePwd()) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "真实账号已完成初始化");
        }
        accounts.updatePassword("admin-01", PasswordHasher.hash(request.password()), false, "admin-01");
        accounts.updateEnabled("admin-01", true, "admin-01");
        sessions.deleteAll("admin-01");
        audit.record("admin-01", "admin", "identity", "ACCOUNT_PROVISION", "admin-01", "SUCCESS");
    }

    private ResetRow resetRow(String requestNo) {
        ResetRow row = accounts.selectResetByNo(requestNo);
        if (row == null) throw new BizException(ErrorCode.BIZ_NOT_FOUND, "找回申请不存在");
        return row;
    }

    private void checkSecret(ResetRow row, String querySecret) {
        if (isBlank(querySecret)
                || !PasswordHasher.sha256(querySecret + ":" + row.requestNo()).equals(row.querySecretHash())) {
            throw new BizException(ErrorCode.AUTH_FORBIDDEN, "核验信息不正确");
        }
    }

    private void require(Actor actor, String permission) {
        if (actor == null) throw new BizException(ErrorCode.AUTH_UNAUTHORIZED);
        actor.requirePermission(permission);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
