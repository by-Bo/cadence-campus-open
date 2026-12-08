package com.campus.modules.academic.controller;

import com.campus.common.api.ApiPaths;
import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.api.Result;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.academic.dto.TeachingClassCreateRequest;
import com.campus.modules.academic.dto.TeachingClassUpdateRequest;
import com.campus.modules.academic.dto.TeachingClassView;
import com.campus.modules.academic.service.TeachingClassService;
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
 * 教学班管理（A12）：/api/admin/teaching-classes。
 *
 * <p>路径使用团队契约的 teaching-classes（开发契约 §3），而非任务书草案里的 class-sections，
 * 二者指向同一张表 {@code acad_teaching_class}。</p>
 */
@RestController
@RequestMapping(ApiPaths.ADMIN + "/teaching-classes")
public class TeachingClassAdminController {

    private final TeachingClassService teachingClassService;
    private final ObjectProvider<AuthContext> authContexts;

    public TeachingClassAdminController(TeachingClassService teachingClassService,
                                        ObjectProvider<AuthContext> authContexts) {
        this.teachingClassService = teachingClassService;
        this.authContexts = authContexts;
    }

    @GetMapping
    public Result<PageResult<TeachingClassView>> page(@RequestParam(required = false) String semesterId,
                                                      @RequestParam(required = false) String courseId,
                                                      @RequestParam(required = false) String keyword,
                                                      @RequestParam(defaultValue = "1") int page,
                                                      @RequestParam(defaultValue = "20") int size) {
        return Result.ok(teachingClassService.page(semesterId, courseId, keyword,
                new PageQuery(page, size)));
    }

    @GetMapping("/{id}")
    public Result<TeachingClassView> detail(@PathVariable String id) {
        return Result.ok(teachingClassService.detail(id));
    }

    @PostMapping
    public Result<TeachingClassView> create(@Valid @RequestBody TeachingClassCreateRequest request) {
        return Result.ok(teachingClassService.create(request, actor()));
    }

    @PutMapping("/{id}")
    public Result<TeachingClassView> update(@PathVariable String id,
                                            @Valid @RequestBody TeachingClassUpdateRequest request) {
        return Result.ok(teachingClassService.update(id, request, actor()));
    }

    private Actor actor() {
        AuthContext context = authContexts.getIfAvailable();
        if (context == null) {
            throw new BizException(ErrorCode.SYS_UNAVAILABLE_DEPENDENCY, "认证上下文尚未就绪，无法记录操作人");
        }
        return context.requireActor();
    }
}
