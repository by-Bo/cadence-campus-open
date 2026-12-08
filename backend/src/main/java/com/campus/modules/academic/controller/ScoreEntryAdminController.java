package com.campus.modules.academic.controller;

import com.campus.common.api.ApiPaths;
import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.api.Result;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.academic.dto.ScoreBatchRequest;
import com.campus.modules.academic.dto.ScoreBatchResult;
import com.campus.modules.academic.dto.ScoreEntryRequest;
import com.campus.modules.academic.dto.ScoreRosterView;
import com.campus.modules.academic.service.ScoreEntryService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * A14 成绩录入：/api/admin/teaching-classes/{teachingClassId}/scores。
 */
@RestController
@RequestMapping(ApiPaths.ADMIN + "/teaching-classes/{teachingClassId}")
public class ScoreEntryAdminController {

    private final ScoreEntryService scoreEntryService;
    private final ObjectProvider<AuthContext> authContexts;

    public ScoreEntryAdminController(ScoreEntryService scoreEntryService,
                                     ObjectProvider<AuthContext> authContexts) {
        this.scoreEntryService = scoreEntryService;
        this.authContexts = authContexts;
    }

    @GetMapping("/scores")
    public Result<PageResult<ScoreRosterView>> roster(@PathVariable String teachingClassId,
                                                      @RequestParam(required = false) String keyword,
                                                      @RequestParam(defaultValue = "1") int page,
                                                      @RequestParam(defaultValue = "20") int size) {
        return Result.ok(scoreEntryService.roster(teachingClassId, keyword, new PageQuery(page, size)));
    }

    @PutMapping("/students/{studentId}/scores")
    public Result<ScoreBatchResult> saveStudent(@PathVariable String teachingClassId,
                                                @PathVariable String studentId,
                                                @Valid @RequestBody ScoreEntryRequest request) {
        return Result.ok(scoreEntryService.saveStudentScores(teachingClassId, studentId, request, actor()));
    }

    @PutMapping("/scores/batch")
    public Result<ScoreBatchResult> saveBatch(@PathVariable String teachingClassId,
                                              @Valid @RequestBody ScoreBatchRequest request) {
        return Result.ok(scoreEntryService.saveBatch(teachingClassId, request, actor()));
    }

    private Actor actor() {
        AuthContext context = authContexts.getIfAvailable();
        if (context == null) {
            throw new BizException(ErrorCode.SYS_UNAVAILABLE_DEPENDENCY, "认证上下文尚未就绪，无法记录操作人");
        }
        return context.requireActor();
    }
}
