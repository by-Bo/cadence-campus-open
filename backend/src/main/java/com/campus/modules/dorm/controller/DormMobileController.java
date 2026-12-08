package com.campus.modules.dorm.controller;

import com.campus.common.api.ApiPaths;
import com.campus.common.api.ErrorCode;
import com.campus.common.api.Result;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.dorm.dto.DormMyView;
import com.campus.modules.dorm.service.DormService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** M17: student dorm placement. */
@RestController
@RequestMapping(ApiPaths.MOBILE + "/dorm")
public class DormMobileController {

    private final DormService service;
    private final ObjectProvider<AuthContext> auth;

    public DormMobileController(DormService service, ObjectProvider<AuthContext> auth) {
        this.service = service;
        this.auth = auth;
    }

    @GetMapping("/my")
    public Result<DormMyView> my() {
        AuthContext context = auth.getIfAvailable();
        if (context == null) throw new BizException(ErrorCode.AUTH_UNAUTHORIZED, "认证链尚未接入");
        Actor actor = context.requireActor();
        return Result.ok(service.my(actor));
    }
}
