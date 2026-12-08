package com.campus.modules.academic.controller;

import com.campus.common.api.ApiPaths;
import com.campus.common.api.ErrorCode;
import com.campus.common.api.Result;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.academic.dto.CalendarOverrideRequest;
import com.campus.modules.academic.dto.CalendarOverrideView;
import com.campus.modules.academic.service.CalendarService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 校历管理（A07）：/api/admin/semesters/{semesterId}/calendar-overrides。
 */
@RestController
@RequestMapping(ApiPaths.ADMIN + "/semesters/{semesterId}/calendar-overrides")
public class CalendarOverrideAdminController {

    private final CalendarService calendarService;
    private final ObjectProvider<AuthContext> authContexts;

    public CalendarOverrideAdminController(CalendarService calendarService,
                                           ObjectProvider<AuthContext> authContexts) {
        this.calendarService = calendarService;
        this.authContexts = authContexts;
    }

    @GetMapping
    public Result<List<CalendarOverrideView>> list(@PathVariable String semesterId) {
        return Result.ok(calendarService.list(semesterId));
    }

    @PostMapping
    public Result<CalendarOverrideView> create(@PathVariable String semesterId,
                                               @Valid @RequestBody CalendarOverrideRequest request) {
        return Result.ok(calendarService.create(semesterId, request, actor()));
    }

    @PutMapping("/{overrideId}")
    public Result<CalendarOverrideView> update(@PathVariable String semesterId,
                                               @PathVariable String overrideId,
                                               @Valid @RequestBody CalendarOverrideRequest request) {
        return Result.ok(calendarService.update(semesterId, overrideId, request, actor()));
    }

    @DeleteMapping("/{overrideId}")
    public Result<Void> delete(@PathVariable String semesterId,
                               @PathVariable String overrideId) {
        calendarService.delete(semesterId, overrideId, actor());
        return Result.ok(null);
    }

    private Actor actor() {
        AuthContext context = authContexts.getIfAvailable();
        if (context == null) {
            throw new BizException(ErrorCode.SYS_UNAVAILABLE_DEPENDENCY, "认证上下文尚未就绪，无法记录操作人");
        }
        return context.requireActor();
    }
}
