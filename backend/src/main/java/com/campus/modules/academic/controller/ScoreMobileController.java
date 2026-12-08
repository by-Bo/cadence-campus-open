package com.campus.modules.academic.controller;

import com.campus.common.api.ApiPaths;
import com.campus.common.api.ErrorCode;
import com.campus.common.api.Result;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.academic.dto.MyScoreView;
import com.campus.modules.academic.service.ScoreReleaseService;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * M11 我的成绩：/api/mobile/my-scores。
 *
 * <p>身份只来自 {@link AuthContext}；不接受 query/header 传入的 studentId，
 * 也不会返回未发布成绩。认证上下文未交付时返回 503，而不是退化成"按 studentId 查询"。</p>
 */
@RestController
@RequestMapping(ApiPaths.MOBILE)
public class ScoreMobileController {

    private final ScoreReleaseService scoreReleaseService;
    private final ObjectProvider<AuthContext> authContexts;

    public ScoreMobileController(ScoreReleaseService scoreReleaseService,
                                 ObjectProvider<AuthContext> authContexts) {
        this.scoreReleaseService = scoreReleaseService;
        this.authContexts = authContexts;
    }

    @GetMapping("/my-scores")
    public Result<List<MyScoreView>> myScores(@RequestParam(required = false) String semesterId,
                                              @RequestParam(required = false) String teachingClassId) {
        AuthContext context = authContexts.getIfAvailable();
        if (context == null) {
            throw new BizException(ErrorCode.SYS_UNAVAILABLE_DEPENDENCY, "认证上下文尚未就绪，无法识别当前用户");
        }
        Actor actor = context.requireActor();
        return Result.ok(scoreReleaseService.myScores(actor.accountId(), semesterId, teachingClassId));
    }
}
