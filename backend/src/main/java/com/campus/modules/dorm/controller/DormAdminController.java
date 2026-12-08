package com.campus.modules.dorm.controller;

import com.campus.common.api.ApiPaths;
import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.api.Result;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.dorm.dto.CheckInRequest;
import com.campus.modules.dorm.dto.CheckoutRequest;
import com.campus.modules.dorm.dto.DormRoomView;
import com.campus.modules.dorm.dto.StayView;
import com.campus.modules.dorm.dto.TransferRequest;
import com.campus.modules.dorm.service.DormService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** A20 / A21: dorm resource ledger and stay handling. */
@RestController
@RequestMapping(ApiPaths.ADMIN + "/dorm")
public class DormAdminController {

    private final DormService service;
    private final ObjectProvider<AuthContext> auth;

    public DormAdminController(DormService service, ObjectProvider<AuthContext> auth) {
        this.service = service;
        this.auth = auth;
    }

    @GetMapping("/rooms")
    public Result<PageResult<DormRoomView>> rooms(@RequestParam(required = false) String building,
                                                  @RequestParam(defaultValue = "1") int page,
                                                  @RequestParam(defaultValue = "20") int size) {
        return Result.ok(service.rooms(actor(), building, new PageQuery(page, size)));
    }

    @GetMapping("/rooms/{roomId}")
    public Result<DormRoomView> room(@PathVariable String roomId) {
        return Result.ok(service.roomDetail(actor(), roomId));
    }

    @GetMapping("/stays")
    public Result<PageResult<StayView>> stays(@RequestParam(defaultValue = "1") int page,
                                              @RequestParam(defaultValue = "20") int size,
                                              @RequestParam(required = false) Boolean active,
                                              @RequestParam(required = false) String studentId,
                                              @RequestParam(required = false) String building) {
        return Result.ok(service.stays(actor(), new PageQuery(page, size), active, studentId, building));
    }

    @GetMapping("/stays/{id}")
    public Result<StayView> stay(@PathVariable String id) {
        return Result.ok(service.stayDetail(actor(), id));
    }

    @PostMapping("/stays")
    public Result<StayView> checkIn(@RequestBody CheckInRequest request) {
        return Result.ok(service.checkIn(actor(), request));
    }

    @PostMapping("/stays/{id}/transfer")
    public Result<StayView> transfer(@PathVariable String id, @RequestBody TransferRequest request) {
        return Result.ok(service.transfer(actor(), id, request));
    }

    @PostMapping("/stays/{id}/checkout")
    public Result<StayView> checkout(@PathVariable String id,
                                     @RequestBody(required = false) CheckoutRequest request) {
        return Result.ok(service.checkout(actor(), id, request));
    }

    private Actor actor() {
        AuthContext context = auth.getIfAvailable();
        if (context == null) throw new BizException(ErrorCode.AUTH_UNAUTHORIZED, "认证链尚未接入");
        return context.requireActor();
    }
}
