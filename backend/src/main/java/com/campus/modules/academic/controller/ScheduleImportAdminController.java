package com.campus.modules.academic.controller;

import com.campus.common.api.ApiPaths;
import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.api.Result;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.academic.dto.ScheduleImportDtos.ChangeRequestView;
import com.campus.modules.academic.dto.ScheduleImportDtos.ReviewDecisionRequest;
import com.campus.modules.academic.service.TeacherScheduleImportService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 教务端课表导入审核入口：/api/admin/schedules/import-requests/**。
 */
@RestController
@RequestMapping(ApiPaths.ADMIN + "/schedules/import-requests")
public class ScheduleImportAdminController {

    private final TeacherScheduleImportService service;
    private final ObjectProvider<AuthContext> authContexts;

    public ScheduleImportAdminController(TeacherScheduleImportService service,
                                         ObjectProvider<AuthContext> authContexts) {
        this.service = service;
        this.authContexts = authContexts;
    }

    @GetMapping
    public Result<PageResult<ChangeRequestView>> list(@RequestParam(required = false) String status,
                                                      @RequestParam(defaultValue = "1") int page,
                                                      @RequestParam(defaultValue = "20") int size) {
        return Result.ok(service.adminRequests(actor(), status, new PageQuery(page, size)));
    }

    @PostMapping("/{id}/approve")
    public Result<ChangeRequestView> approve(@PathVariable String id,
                                             @RequestBody(required = false) ReviewDecisionRequest req) {
        return Result.ok(service.approve(id, req == null ? null : req.comment(), actor()));
    }

    @PostMapping("/{id}/reject")
    public Result<ChangeRequestView> reject(@PathVariable String id,
                                            @RequestBody(required = false) ReviewDecisionRequest req) {
        return Result.ok(service.reject(id, req == null ? null : req.comment(), actor()));
    }

    private Actor actor() {
        AuthContext ctx = authContexts.getIfAvailable();
        if (ctx == null) throw new BizException(ErrorCode.SYS_UNAVAILABLE_DEPENDENCY, "认证上下文尚未就绪");
        return ctx.requireActor();
    }
}
