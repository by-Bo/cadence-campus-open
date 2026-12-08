package com.campus.modules.academic.controller;

import com.campus.common.api.ApiPaths;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.api.Result;
import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.academic.dto.SemesterCreateRequest;
import com.campus.modules.academic.dto.SemesterUpdateRequest;
import com.campus.modules.academic.dto.SemesterView;
import com.campus.modules.academic.service.SemesterService;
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
 * 学期管理（A07）：/api/admin/semesters。
 *
 * <p>读接口不需要操作人；写接口的操作人来自 {@link AuthContext}（由身份负责人实现），
 * 在认证上下文尚未交付前，写接口返回 503，而不是伪造操作人。</p>
 */
@RestController
@RequestMapping(ApiPaths.ADMIN + "/semesters")
public class SemesterAdminController {

    private final SemesterService semesterService;
    private final ObjectProvider<AuthContext> authContexts;

    public SemesterAdminController(SemesterService semesterService,
                                   ObjectProvider<AuthContext> authContexts) {
        this.semesterService = semesterService;
        this.authContexts = authContexts;
    }

    @GetMapping
    public Result<PageResult<SemesterView>> page(@RequestParam(required = false) String keyword,
                                                 @RequestParam(required = false) Boolean enabled,
                                                 @RequestParam(defaultValue = "1") int page,
                                                 @RequestParam(defaultValue = "20") int size) {
        return Result.ok(semesterService.page(keyword, enabled, new PageQuery(page, size)));
    }

    @GetMapping("/{id}")
    public Result<SemesterView> detail(@PathVariable String id) {
        return Result.ok(semesterService.detail(id));
    }

    @PostMapping
    public Result<SemesterView> create(@Valid @RequestBody SemesterCreateRequest request) {
        return Result.ok(semesterService.create(request, actor()));
    }

    @PutMapping("/{id}")
    public Result<SemesterView> update(@PathVariable String id,
                                       @Valid @RequestBody SemesterUpdateRequest request) {
        return Result.ok(semesterService.update(id, request, actor()));
    }

    private Actor actor() {
        AuthContext context = authContexts.getIfAvailable();
        if (context == null) {
            throw new BizException(ErrorCode.SYS_UNAVAILABLE_DEPENDENCY, "认证上下文尚未就绪，无法记录操作人");
        }
        return context.requireActor();
    }
}
