package com.campus.modules.identity.controller;

import com.campus.common.api.Result;
import com.campus.framework.aop.RateLimit;
import com.campus.framework.security.AuthContext;
import com.campus.modules.identity.dto.IdentityRequests.*;
import com.campus.modules.identity.dto.LoginRequest;
import com.campus.modules.identity.service.IdentityService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final IdentityService identity;
    private final AuthContext auth;

    public AuthController(IdentityService identity, AuthContext auth) {
        this.identity = identity;
        this.auth = auth;
    }

    public record RoleSwitchRequest(String role) {}

    @PostMapping("/login")
    public Result<?> login(@Valid @RequestBody LoginRequest request) {
        return Result.ok(identity.login(request));
    }

    @PostMapping("/register")
    @RateLimit(value = "student-registration", permits = 8, seconds = 60, authenticated = false)
    public Result<Void> register(@Valid @RequestBody RegistrationRequest request) {
        identity.register(request);
        return Result.ok(null);
    }

    @PostMapping("/bootstrap")
    public Result<Void> bootstrap(@RequestBody BootstrapRequest request) {
        identity.bootstrap(request);
        return Result.ok(null);
    }

    @GetMapping("/me")
    public Result<?> me() {
        return Result.ok(identity.me(auth.requireActor()));
    }

    @PostMapping("/switch-role")
    public Result<?> switchRole(@RequestBody RoleSwitchRequest request) {
        return Result.ok(identity.switchRole(auth.requireActor(), request.role()));
    }

    @PostMapping("/logout")
    public Result<Void> logout() {
        identity.logout(auth.requireActor());
        return Result.ok(null);
    }

    @PostMapping("/change-password")
    public Result<Void> changePassword(@RequestBody ChangePasswordRequest request) {
        identity.changePassword(auth.requireActor(), request);
        return Result.ok(null);
    }

    @PostMapping("/password-resets/apply")
    public Result<?> applyReset(@RequestBody ResetApplyRequest request) {
        return Result.ok(identity.applyReset(request));
    }

    @GetMapping("/password-resets/{requestNo}/progress")
    public Result<?> resetProgress(@PathVariable String requestNo, @RequestParam String querySecret) {
        return Result.ok(identity.resetProgress(requestNo, querySecret));
    }

    @PostMapping("/password-resets/{requestNo}/verify")
    public Result<?> verifyReset(@PathVariable String requestNo, @RequestBody ResetVerifyRequest request) {
        return Result.ok(identity.verifyReset(requestNo, request));
    }

    @PostMapping("/password-resets/confirm")
    public Result<Void> confirmReset(@RequestBody ResetConfirmRequest request) {
        identity.confirmReset(request);
        return Result.ok(null);
    }
}
