package com.campus.modules.analytics.controller;

import com.campus.common.api.ApiPaths;
import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.api.Result;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.analytics.dto.AlertView;
import com.campus.modules.analytics.dto.DrilldownRow;
import com.campus.modules.analytics.dto.OverviewView;
import com.campus.modules.analytics.service.AnalyticsService;
import java.time.LocalDate;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** A36: business statistics with summary, same-filter drill-down and alerts. */
@RestController
@RequestMapping(ApiPaths.ADMIN + "/analytics")
public class AnalyticsAdminController {

    private final AnalyticsService service;
    private final ObjectProvider<AuthContext> auth;

    public AnalyticsAdminController(AnalyticsService service, ObjectProvider<AuthContext> auth) {
        this.service = service;
        this.auth = auth;
    }

    @GetMapping("/overview")
    public Result<OverviewView> overview(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate through,
            @RequestParam(required = false) String spaceId) {
        return Result.ok(service.overview(actor(), from, through, spaceId));
    }

    @GetMapping("/drilldown")
    public Result<PageResult<DrilldownRow>> drilldown(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate through,
            @RequestParam(required = false) String spaceId,
            @RequestParam String metricCode,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return Result.ok(service.drilldown(actor(), from, through, spaceId, metricCode, new PageQuery(page, size)));
    }

    @GetMapping("/alerts")
    public Result<AlertView> alerts(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate through,
            @RequestParam(required = false) String spaceId) {
        return Result.ok(service.alerts(actor(), from, through, spaceId));
    }

    private Actor actor() {
        AuthContext context = auth.getIfAvailable();
        if (context == null) throw new BizException(ErrorCode.AUTH_UNAUTHORIZED, "认证链尚未接入");
        return context.requireActor();
    }
}
