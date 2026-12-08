package com.campus.modules.attendance.controller;

import com.campus.common.api.ApiPaths;
import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.api.Result;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.attendance.dto.AttendancePublishSession;
import com.campus.modules.attendance.dto.AttendanceTaskCancelRequest;
import com.campus.modules.attendance.dto.AttendanceTaskCreateRequest;
import com.campus.modules.attendance.dto.AttendanceTaskDetailView;
import com.campus.modules.attendance.dto.AttendanceTaskView;
import com.campus.modules.attendance.service.AttendanceTaskService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * A16 教师考勤任务管理：/api/admin/attendance/tasks。
 *
 * <p>教师身份来自服务端 AuthContext；查询只返回本人任教教学班的任务。</p>
 */
@RestController
@RequestMapping(ApiPaths.ADMIN + "/attendance/tasks")
public class AttendanceTaskAdminController {

    private final AttendanceTaskService taskService;
    private final ObjectProvider<AuthContext> authContexts;

    public AttendanceTaskAdminController(AttendanceTaskService taskService,
                                         ObjectProvider<AuthContext> authContexts) {
        this.taskService = taskService;
        this.authContexts = authContexts;
    }

    @GetMapping
    public Result<PageResult<AttendanceTaskView>> page(
            @RequestParam(required = false) String semesterId,
            @RequestParam(required = false) String teachingClassId,
            @RequestParam(required = false) String taskStatus,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return Result.ok(taskService.page(semesterId, teachingClassId, taskStatus, dateFrom, dateTo,
                new PageQuery(page, size), actor()));
    }

    @GetMapping("/publishable-sessions")
    public Result<List<AttendancePublishSession>> publishableSessions(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from) {
        return Result.ok(taskService.publishableSessions(from, actor()));
    }

    @PostMapping
    public Result<AttendanceTaskDetailView> create(
            @Valid @RequestBody AttendanceTaskCreateRequest request) {
        return Result.ok(taskService.create(request, actor()));
    }

    @GetMapping("/{taskId}")
    public Result<AttendanceTaskDetailView> detail(@PathVariable String taskId) {
        return Result.ok(taskService.detail(taskId, actor()));
    }

    @PostMapping("/{taskId}/close")
    public Result<AttendanceTaskDetailView> close(@PathVariable String taskId) {
        return Result.ok(taskService.close(taskId, actor()));
    }

    @PostMapping("/{taskId}/cancel")
    public Result<AttendanceTaskDetailView> cancel(
            @PathVariable String taskId,
            @Valid @RequestBody(required = false) AttendanceTaskCancelRequest request) {
        return Result.ok(taskService.cancel(taskId, request == null ? null : request.reason(), actor()));
    }

    private Actor actor() {
        AuthContext context = authContexts.getIfAvailable();
        if (context == null) {
            throw new BizException(ErrorCode.SYS_UNAVAILABLE_DEPENDENCY, "认证上下文尚未就绪，无法识别操作人");
        }
        return context.requireActor();
    }
}
