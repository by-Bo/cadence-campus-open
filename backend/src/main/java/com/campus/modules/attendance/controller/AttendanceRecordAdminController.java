package com.campus.modules.attendance.controller;

import com.campus.common.api.ApiPaths;
import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.api.Result;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.attendance.dto.AttendanceCorrectionRequest;
import com.campus.modules.attendance.dto.AttendanceCorrectionView;
import com.campus.modules.attendance.dto.AttendanceRecordView;
import com.campus.modules.attendance.service.AttendanceRecordService;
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
 * A17 考勤记录管理：
 * <ul>
 *   <li>GET  /api/admin/attendance/records</li>
 *   <li>POST /api/admin/attendance/tasks/{taskId}/students/{studentId}/correction</li>
 *   <li>GET  /api/admin/attendance/tasks/{taskId}/students/{studentId}/corrections</li>
 * </ul>
 */
@RestController
@RequestMapping(ApiPaths.ADMIN + "/attendance")
public class AttendanceRecordAdminController {

    private final AttendanceRecordService recordService;
    private final ObjectProvider<AuthContext> authContexts;

    public AttendanceRecordAdminController(AttendanceRecordService recordService,
                                           ObjectProvider<AuthContext> authContexts) {
        this.recordService = recordService;
        this.authContexts = authContexts;
    }

    @GetMapping("/records")
    public Result<PageResult<AttendanceRecordView>> page(
            @RequestParam(required = false) String taskId,
            @RequestParam(required = false) String teachingClassId,
            @RequestParam(required = false) String studentNo,
            @RequestParam(required = false) String studentName,
            @RequestParam(required = false) String attendanceStatus,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return Result.ok(recordService.page(taskId, teachingClassId, studentNo, studentName,
                attendanceStatus, dateFrom, dateTo, new PageQuery(page, size), actor()));
    }

    @PostMapping("/tasks/{taskId}/students/{studentId}/correction")
    public Result<AttendanceRecordView> correct(@PathVariable String taskId,
                                                @PathVariable String studentId,
                                                @Valid @RequestBody AttendanceCorrectionRequest request) {
        return Result.ok(recordService.correct(taskId, studentId, request, actor()));
    }

    @GetMapping("/tasks/{taskId}/students/{studentId}/corrections")
    public Result<List<AttendanceCorrectionView>> corrections(@PathVariable String taskId,
                                                              @PathVariable String studentId) {
        return Result.ok(recordService.corrections(taskId, studentId, actor()));
    }

    private Actor actor() {
        AuthContext context = authContexts.getIfAvailable();
        if (context == null) {
            throw new BizException(ErrorCode.SYS_UNAVAILABLE_DEPENDENCY, "认证上下文尚未就绪，无法识别操作人");
        }
        return context.requireActor();
    }
}
