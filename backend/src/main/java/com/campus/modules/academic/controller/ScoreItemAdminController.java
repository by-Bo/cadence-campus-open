package com.campus.modules.academic.controller;

import com.campus.common.api.ApiPaths;
import com.campus.common.api.ErrorCode;
import com.campus.common.api.Result;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.academic.dto.ScoreItemRequest;
import com.campus.modules.academic.dto.ScoreItemView;
import com.campus.modules.academic.service.ScoreItemService;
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
 * A14 成绩分项配置：/api/admin/teaching-classes/{teachingClassId}/score-items。
 */
@RestController
@RequestMapping(ApiPaths.ADMIN + "/teaching-classes/{teachingClassId}/score-items")
public class ScoreItemAdminController {

    private final ScoreItemService scoreItemService;
    private final ObjectProvider<AuthContext> authContexts;

    public ScoreItemAdminController(ScoreItemService scoreItemService,
                                    ObjectProvider<AuthContext> authContexts) {
        this.scoreItemService = scoreItemService;
        this.authContexts = authContexts;
    }

    @GetMapping
    public Result<List<ScoreItemView>> list(@PathVariable String teachingClassId) {
        return Result.ok(scoreItemService.list(teachingClassId));
    }

    @PostMapping
    public Result<ScoreItemView> create(@PathVariable String teachingClassId,
                                        @Valid @RequestBody ScoreItemRequest request) {
        return Result.ok(scoreItemService.create(teachingClassId, request, actor()));
    }

    @PutMapping("/{itemId}")
    public Result<ScoreItemView> update(@PathVariable String teachingClassId,
                                        @PathVariable String itemId,
                                        @Valid @RequestBody ScoreItemRequest request) {
        return Result.ok(scoreItemService.update(teachingClassId, itemId, request, actor()));
    }

    @DeleteMapping("/{itemId}")
    public Result<Void> delete(@PathVariable String teachingClassId,
                               @PathVariable String itemId) {
        scoreItemService.delete(teachingClassId, itemId, actor());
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
