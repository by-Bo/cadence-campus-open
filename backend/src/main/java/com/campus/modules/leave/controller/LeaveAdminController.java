package com.campus.modules.leave.controller;

import com.campus.common.api.ApiPaths;
import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.api.Result;
import com.campus.common.constant.CampusConstants;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.leave.dto.LeaveDecisionRequest;
import com.campus.modules.leave.dto.LeaveSummary;
import com.campus.modules.leave.dto.LeaveView;
import com.campus.modules.leave.service.LeaveService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Counselor / administrator side of the leave workflow. */
@RestController
@RequestMapping(ApiPaths.ADMIN + "/leaves")
public class LeaveAdminController {

    private final LeaveService service;
    private final ObjectProvider<AuthContext> auth;

    public LeaveAdminController(LeaveService service, ObjectProvider<AuthContext> auth) {
        this.service = service;
        this.auth = auth;
    }

    @GetMapping
    public Result<PageResult<LeaveSummary>> page(@RequestParam(defaultValue = "1") int page,
                                                 @RequestParam(defaultValue = "20") int size,
                                                 @RequestParam(required = false) String status,
                                                 @RequestParam(required = false) String studentId,
                                                 @RequestParam(required = false) Long from,
                                                 @RequestParam(required = false) Long through,
                                                 @RequestParam(required = false) String keyword) {
        return Result.ok(service.adminPage(actor(), new PageQuery(page, size), status, studentId, from, through, keyword));
    }

    @GetMapping("/{id}")
    public Result<LeaveView> detail(@PathVariable String id) {
        return Result.ok(service.adminView(actor(), id));
    }

    @PostMapping("/{id}/approve")
    public Result<LeaveView> approve(@PathVariable String id,
                                     @RequestHeader(value = CampusConstants.IDEMPOTENCY_HEADER, required = false) String idemKey,
                                     @RequestBody(required = false) LeaveDecisionRequest request) {
        return Result.ok(service.approve(actor(), id, idemKey, request == null ? null : request.reason()));
    }

    @PostMapping("/{id}/reject")
    public Result<LeaveView> reject(@PathVariable String id,
                                    @RequestHeader(value = CampusConstants.IDEMPOTENCY_HEADER, required = false) String idemKey,
                                    @RequestBody(required = false) LeaveDecisionRequest request) {
        return Result.ok(service.reject(actor(), id, idemKey, request == null ? null : request.reason()));
    }

    @PostMapping("/{id}/confirm-close")
    public Result<LeaveView> confirmClose(@PathVariable String id,
                                          @RequestHeader(value = CampusConstants.IDEMPOTENCY_HEADER, required = false) String idemKey,
                                          @RequestBody(required = false) LeaveDecisionRequest request) {
        return Result.ok(service.confirmClose(actor(), id, idemKey, request == null ? null : request.reason()));
    }

    private Actor actor() {
        AuthContext context = auth.getIfAvailable();
        if (context == null) throw new BizException(ErrorCode.AUTH_UNAUTHORIZED, "认证链尚未接入");
        return context.requireActor();
    }
}
