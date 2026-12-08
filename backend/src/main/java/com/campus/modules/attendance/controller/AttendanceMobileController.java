package com.campus.modules.attendance.controller;

import com.campus.common.api.ApiPaths;
import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.api.Result;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.attendance.dto.AttendanceCheckInResult;
import com.campus.modules.attendance.dto.StudentAttendanceTaskView;
import com.campus.modules.attendance.service.AttendanceStudentService;
import java.time.LocalDate;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * M13 学生考勤与签到：/api/mobile/attendance/tasks。
 *
 * <p>学生身份只取 AuthContext，不接收 studentId 参数。</p>
 */
@RestController
@RequestMapping(ApiPaths.MOBILE + "/attendance/tasks")
public class AttendanceMobileController {

    private final AttendanceStudentService studentService;
    private final ObjectProvider<AuthContext> authContexts;

    public AttendanceMobileController(AttendanceStudentService studentService,
                                      ObjectProvider<AuthContext> authContexts) {
        this.studentService = studentService;
        this.authContexts = authContexts;
    }

    @GetMapping
    public Result<PageResult<StudentAttendanceTaskView>> myTasks(
            @RequestParam(required = false) String semesterId,
            @RequestParam(required = false) String courseId,
            @RequestParam(required = false) String taskStatus,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return Result.ok(studentService.myTasks(semesterId, courseId, taskStatus, dateFrom, dateTo,
                new PageQuery(page, size), actor()));
    }

    @GetMapping("/{taskId}")
    public Result<StudentAttendanceTaskView> detail(@PathVariable String taskId) {
        return Result.ok(studentService.detail(taskId, actor()));
    }

    @PostMapping("/{taskId}/check-in")
    public Result<AttendanceCheckInResult> checkIn(@PathVariable String taskId) {
        return Result.ok(studentService.checkIn(taskId, actor()));
    }

    private Actor actor() {
        AuthContext context = authContexts.getIfAvailable();
        if (context == null) {
            throw new BizException(ErrorCode.SYS_UNAVAILABLE_DEPENDENCY, "认证上下文尚未就绪，无法识别登录学生");
        }
        return context.requireActor();
    }
}
