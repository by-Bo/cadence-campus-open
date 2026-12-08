package com.campus.modules.academic.controller;

import com.campus.common.api.ApiPaths;
import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.api.Result;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.academic.dto.ScheduleConflictCheckRequest;
import com.campus.modules.academic.dto.ScheduleConflictCheckResult;
import com.campus.modules.academic.dto.ScheduleCreateRequest;
import com.campus.modules.academic.dto.ScheduleCreateResult;
import com.campus.modules.academic.dto.ScheduleUpdateRequest;
import com.campus.modules.academic.dto.ScheduleView;
import com.campus.modules.academic.service.ScheduleService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * A13 排课管理：/api/admin/schedules。
 */
@RestController
@RequestMapping(ApiPaths.ADMIN + "/schedules")
public class ScheduleAdminController {

    private final ScheduleService scheduleService;
    private final ObjectProvider<AuthContext> authContexts;

    public ScheduleAdminController(ScheduleService scheduleService,
                                   ObjectProvider<AuthContext> authContexts) {
        this.scheduleService = scheduleService;
        this.authContexts = authContexts;
    }

    @GetMapping
    public Result<PageResult<ScheduleView>> page(@RequestParam(required = false) String semesterId,
                                                 @RequestParam(required = false) String teachingClassId,
                                                 @RequestParam(required = false) String courseId,
                                                 @RequestParam(required = false) String teacherId,
                                                 @RequestParam(required = false) String roomId,
                                                 @RequestParam(required = false) Integer weekday,
                                                 @RequestParam(required = false) Integer week,
                                                 @RequestParam(defaultValue = "1") int page,
                                                 @RequestParam(defaultValue = "20") int size) {
        return Result.ok(scheduleService.page(semesterId, teachingClassId, courseId, teacherId,
                roomId, weekday, week, new PageQuery(page, size)));
    }

    @GetMapping("/{id}")
    public Result<ScheduleView> detail(@PathVariable String id) {
        return Result.ok(scheduleService.detail(id));
    }

    @PostMapping
    public Result<ScheduleCreateResult> create(@Valid @RequestBody ScheduleCreateRequest request) {
        return Result.ok(scheduleService.create(request, actor()));
    }

    @PutMapping("/{id}")
    public Result<ScheduleView> update(@PathVariable String id,
                                       @Valid @RequestBody ScheduleUpdateRequest request) {
        return Result.ok(scheduleService.update(id, request, actor()));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable String id) {
        scheduleService.delete(id, actor());
        return Result.ok(null);
    }

    /** 冲突预检查：不写库、不登记占用。 */
    @PostMapping("/conflict-check")
    public Result<ScheduleConflictCheckResult> conflictCheck(
            @Valid @RequestBody ScheduleConflictCheckRequest request) {
        return Result.ok(scheduleService.checkConflict(request));
    }

    private Actor actor() {
        AuthContext context = authContexts.getIfAvailable();
        if (context == null) {
            throw new BizException(ErrorCode.SYS_UNAVAILABLE_DEPENDENCY, "认证上下文尚未就绪，无法记录操作人");
        }
        return context.requireActor();
    }
}
