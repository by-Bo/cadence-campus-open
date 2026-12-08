package com.campus.modules.academic.controller;

import com.campus.common.api.ApiPaths;
import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.api.Result;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.academic.dto.EnrollmentAddRequest;
import com.campus.modules.academic.dto.EnrollmentBatchRequest;
import com.campus.modules.academic.dto.EnrollmentBatchResult;
import com.campus.modules.academic.dto.EnrollmentStudentView;
import com.campus.modules.academic.service.EnrollmentService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 教学班学生名单：/api/admin/teaching-classes/{teachingClassId}/students。
 */
@RestController
@RequestMapping(ApiPaths.ADMIN + "/teaching-classes/{teachingClassId}/students")
public class TeachingClassEnrollmentController {

    private final EnrollmentService enrollmentService;
    private final ObjectProvider<AuthContext> authContexts;

    public TeachingClassEnrollmentController(EnrollmentService enrollmentService,
                                             ObjectProvider<AuthContext> authContexts) {
        this.enrollmentService = enrollmentService;
        this.authContexts = authContexts;
    }

    @GetMapping
    public Result<PageResult<EnrollmentStudentView>> students(
            @PathVariable String teachingClassId,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return Result.ok(enrollmentService.students(teachingClassId, keyword,
                new PageQuery(page, size)));
    }

    @PostMapping
    public Result<EnrollmentBatchResult> add(@PathVariable String teachingClassId,
                                             @Valid @RequestBody EnrollmentAddRequest request) {
        return Result.ok(enrollmentService.addStudent(teachingClassId, request, actor()));
    }

    @PostMapping("/batch")
    public Result<EnrollmentBatchResult> addBatch(@PathVariable String teachingClassId,
                                                  @Valid @RequestBody EnrollmentBatchRequest request) {
        return Result.ok(enrollmentService.addStudents(teachingClassId, request, actor()));
    }

    @DeleteMapping("/{studentId}")
    public Result<Void> remove(@PathVariable String teachingClassId,
                               @PathVariable String studentId) {
        enrollmentService.removeStudent(teachingClassId, studentId, actor());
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
