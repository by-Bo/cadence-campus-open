package com.campus.modules.academic.controller;

import com.campus.common.api.ApiPaths;
import com.campus.common.api.ErrorCode;
import com.campus.common.api.Result;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.academic.dto.CorrectionRequest;
import com.campus.modules.academic.dto.CorrectionView;
import com.campus.modules.academic.dto.PublishResult;
import com.campus.modules.academic.dto.ScoreCorrectionView;
import com.campus.modules.academic.service.ScoreReleaseService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * A14 成绩发布与更正：/api/admin/teaching-classes/{teachingClassId}/scores/publish、
 * /students/{studentId}/scores/correction。
 */
@RestController
@RequestMapping(ApiPaths.ADMIN + "/teaching-classes/{teachingClassId}")
public class ScoreReleaseAdminController {

    private final ScoreReleaseService scoreReleaseService;
    private final ObjectProvider<AuthContext> authContexts;

    public ScoreReleaseAdminController(ScoreReleaseService scoreReleaseService,
                                       ObjectProvider<AuthContext> authContexts) {
        this.scoreReleaseService = scoreReleaseService;
        this.authContexts = authContexts;
    }

    @PostMapping("/scores/publish")
    public Result<PublishResult> publish(@PathVariable String teachingClassId) {
        return Result.ok(scoreReleaseService.publish(teachingClassId, actor()));
    }

    @PutMapping("/students/{studentId}/scores/correction")
    public Result<CorrectionView> correct(@PathVariable String teachingClassId,
                                          @PathVariable String studentId,
                                          @Valid @RequestBody CorrectionRequest request) {
        return Result.ok(scoreReleaseService.correct(teachingClassId, studentId, request, actor()));
    }

    @GetMapping("/students/{studentId}/scores/corrections")
    public Result<List<ScoreCorrectionView>> corrections(@PathVariable String teachingClassId,
                                                         @PathVariable String studentId) {
        return Result.ok(scoreReleaseService.corrections(teachingClassId, studentId));
    }

    private Actor actor() {
        AuthContext context = authContexts.getIfAvailable();
        if (context == null) {
            throw new BizException(ErrorCode.SYS_UNAVAILABLE_DEPENDENCY, "认证上下文尚未就绪，无法记录操作人");
        }
        return context.requireActor();
    }
}
