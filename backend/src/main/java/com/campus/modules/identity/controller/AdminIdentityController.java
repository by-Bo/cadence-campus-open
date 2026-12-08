package com.campus.modules.identity.controller;

import com.campus.common.api.PageQuery;
import com.campus.common.api.Result;
import com.campus.framework.security.AuthContext;
import com.campus.modules.identity.dto.IdentityRequests.*;
import com.campus.modules.identity.service.IdentityService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
public class AdminIdentityController {
    private final IdentityService identity;
    private final AuthContext auth;

    public AdminIdentityController(IdentityService identity, AuthContext auth) {
        this.identity = identity;
        this.auth = auth;
    }

    @GetMapping("/accounts")
    public Result<?> accounts(@RequestParam(required = false) String accountNo,
                              @RequestParam(required = false) String displayName,
                              @RequestParam(required = false) Boolean enabled,
                              @RequestParam(required = false) String role,
                              @RequestParam(defaultValue = "1") int page,
                              @RequestParam(defaultValue = "20") int size) {
        return Result.ok(identity.accounts(auth.requireActor(), accountNo, displayName, enabled,
                role, new PageQuery(page, size)));
    }

    @PostMapping("/accounts")
    public Result<?> createAccount(@RequestBody AccountCreateRequest request) {
        return Result.ok(identity.createAccount(auth.requireActor(), request));
    }

    @PutMapping("/accounts/{id}")
    public Result<?> updateAccount(@PathVariable String id, @RequestBody AccountUpdateRequest request) {
        return Result.ok(identity.updateAccount(auth.requireActor(), id, request));
    }

    @GetMapping("/roles")
    public Result<?> roles() {
        return Result.ok(identity.roles(auth.requireActor()));
    }

    @PutMapping("/roles/{code}")
    public Result<?> updateRole(@PathVariable String code, @RequestBody RoleUpdateRequest request) {
        return Result.ok(identity.updateRole(auth.requireActor(), code, request));
    }

    @GetMapping("/orgs")
    public Result<?> orgs(@RequestParam(required = false) String parentId,
                          @RequestParam(required = false) String nodeType,
                          @RequestParam(defaultValue = "1") int page,
                          @RequestParam(defaultValue = "20") int size) {
        return Result.ok(identity.orgs(auth.requireActor(), parentId, nodeType, new PageQuery(page, size)));
    }

    @PostMapping("/orgs")
    public Result<?> createOrg(@RequestBody OrgCreateRequest request) {
        return Result.ok(identity.createOrg(auth.requireActor(), request));
    }

    @PutMapping("/orgs/{id}")
    public Result<?> updateOrg(@PathVariable String id, @RequestBody OrgUpdateRequest request) {
        return Result.ok(identity.updateOrg(auth.requireActor(), id, request));
    }

    @GetMapping("/orgs/{id}/members")
    public Result<?> members(@PathVariable String id) {
        return Result.ok(identity.members(auth.requireActor(), id));
    }

    @PostMapping("/orgs/{id}/members")
    public Result<?> addMember(@PathVariable String id, @RequestBody MemberRequest request) {
        return Result.ok(identity.addMember(auth.requireActor(), id, request));
    }

    @DeleteMapping("/orgs/{orgId}/members/{accountId}")
    public Result<Void> removeMember(@PathVariable String orgId, @PathVariable String accountId) {
        identity.removeMember(auth.requireActor(), orgId, accountId);
        return Result.ok(null);
    }

    @GetMapping("/password-resets")
    public Result<?> resetRequests(@RequestParam(required = false) String status,
                                   @RequestParam(defaultValue = "1") int page,
                                   @RequestParam(defaultValue = "20") int size) {
        return Result.ok(identity.resetRequests(auth.requireActor(), status, new PageQuery(page, size)));
    }

    @PostMapping("/password-resets/{requestNo}/approve")
    public Result<?> approveReset(@PathVariable String requestNo) {
        return Result.ok(identity.approveReset(auth.requireActor(), requestNo));
    }
}
