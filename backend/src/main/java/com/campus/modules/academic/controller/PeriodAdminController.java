package com.campus.modules.academic.controller;

import com.campus.common.api.ApiPaths;
import com.campus.common.api.ErrorCode;
import com.campus.common.api.Result;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.academic.dto.PeriodRequest;
import com.campus.modules.academic.dto.PeriodView;
import com.campus.modules.academic.service.AcademicPeriodService;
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
 * 节次管理（A07）：/api/admin/semesters/{semesterId}/periods。
 */
@RestController
@RequestMapping(ApiPaths.ADMIN + "/semesters/{semesterId}/periods")
public class PeriodAdminController {

    private final AcademicPeriodService periodService;
    private final ObjectProvider<AuthContext> authContexts;

    public PeriodAdminController(AcademicPeriodService periodService,
                                 ObjectProvider<AuthContext> authContexts) {
        this.periodService = periodService;
        this.authContexts = authContexts;
    }

    @GetMapping
    public Result<List<PeriodView>> list(@PathVariable String semesterId) {
        return Result.ok(periodService.list(semesterId));
    }

    @PostMapping
    public Result<PeriodView> create(@PathVariable String semesterId,
                                     @Valid @RequestBody PeriodRequest request) {
        return Result.ok(periodService.create(semesterId, request, actor()));
    }

    @PutMapping("/{periodId}")
    public Result<PeriodView> update(@PathVariable String semesterId,
                                     @PathVariable String periodId,
                                     @Valid @RequestBody PeriodRequest request) {
        return Result.ok(periodService.update(semesterId, periodId, request, actor()));
    }

    @DeleteMapping("/{periodId}")
    public Result<Void> delete(@PathVariable String semesterId,
                               @PathVariable String periodId) {
        periodService.delete(semesterId, periodId, actor());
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
