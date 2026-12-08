package com.campus.modules.identity.controller;

import com.campus.common.api.Result;
import com.campus.framework.security.AuthContext;
import com.campus.modules.identity.dto.IdentityRequests.ProfileUpdateRequest;
import com.campus.modules.identity.service.IdentityService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/mobile/me")
public class MobileIdentityController {
    private final IdentityService identity;
    private final AuthContext auth;

    public MobileIdentityController(IdentityService identity, AuthContext auth) {
        this.identity = identity;
        this.auth = auth;
    }

    @GetMapping("/profile")
    public Result<?> profile() {
        return Result.ok(identity.profile(auth.requireActor()));
    }

    @PutMapping("/profile")
    public Result<?> saveProfile(@RequestBody ProfileUpdateRequest request) {
        return Result.ok(identity.updateProfile(auth.requireActor(), request));
    }

    @GetMapping("/roles")
    public Result<?> roles() {
        return Result.ok(identity.myRoles(auth.requireActor()));
    }
}
