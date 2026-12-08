package com.campus.modules.academic.controller;

import com.campus.common.api.ApiPaths;
import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.api.Result;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.academic.dto.CourseCreateRequest;
import com.campus.modules.academic.dto.CourseUpdateRequest;
import com.campus.modules.academic.dto.CourseView;
import com.campus.modules.academic.service.CourseService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 课程管理（A11）：/api/admin/courses。
 *
 * <p>写接口的操作人来自 {@link AuthContext}；认证上下文未就绪时返回 503，不伪造操作人。</p>
 */
@RestController
@RequestMapping(ApiPaths.ADMIN + "/courses")
public class CourseAdminController {

    private final CourseService courseService;
    private final ObjectProvider<AuthContext> authContexts;

    public CourseAdminController(CourseService courseService,
                                 ObjectProvider<AuthContext> authContexts) {
        this.courseService = courseService;
        this.authContexts = authContexts;
    }

    @GetMapping
    public Result<PageResult<CourseView>> page(@RequestParam(required = false) String keyword,
                                               @RequestParam(required = false) String status,
                                               @RequestParam(defaultValue = "1") int page,
                                               @RequestParam(defaultValue = "20") int size) {
        return Result.ok(courseService.page(keyword, status, new PageQuery(page, size)));
    }

    @GetMapping("/{id}")
    public Result<CourseView> detail(@PathVariable String id) {
        return Result.ok(courseService.detail(id));
    }

    @PostMapping
    public Result<CourseView> create(@Valid @RequestBody CourseCreateRequest request) {
        return Result.ok(courseService.create(request, actor()));
    }

    @PutMapping("/{id}")
    public Result<CourseView> update(@PathVariable String id,
                                     @Valid @RequestBody CourseUpdateRequest request) {
        return Result.ok(courseService.update(id, request, actor()));
    }

    @PutMapping("/{id}/disable")
    public Result<CourseView> disable(@PathVariable String id) {
        return Result.ok(courseService.disable(id, actor()));
    }

    private Actor actor() {
        AuthContext context = authContexts.getIfAvailable();
        if (context == null) {
            throw new BizException(ErrorCode.SYS_UNAVAILABLE_DEPENDENCY, "认证上下文尚未就绪，无法记录操作人");
        }
        return context.requireActor();
    }
}
