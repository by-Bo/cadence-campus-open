package com.campus.modules.academic.controller;

import com.campus.common.api.ApiPaths;
import com.campus.common.api.ErrorCode;
import com.campus.common.api.Result;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.academic.dto.TimetableView;
import com.campus.modules.academic.service.TimetableService;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * M09 移动端课表：/api/mobile/my-schedule（学生）、/api/mobile/my-teaching-schedule（教师）。
 *
 * <p>身份只来自 {@link AuthContext}，不接受 query/header 传入的 studentId/teacherId。
 * 认证上下文未交付前这两个接口返回 503，而不是退化成"按 studentId 查询"的伪安全接口。</p>
 */
@RestController
@RequestMapping(ApiPaths.MOBILE)
public class TimetableMobileController {

    private final TimetableService timetableService;
    private final ObjectProvider<AuthContext> authContexts;

    public TimetableMobileController(TimetableService timetableService,
                                     ObjectProvider<AuthContext> authContexts) {
        this.timetableService = timetableService;
        this.authContexts = authContexts;
    }

    @GetMapping("/my-schedule")
    public Result<List<TimetableView>> mySchedule(@RequestParam String semesterId,
                                                  @RequestParam(required = false) Integer week) {
        Actor actor = actor();
        return Result.ok(timetableService.studentTimetable(actor.accountId(), semesterId, week));
    }

    @GetMapping("/my-teaching-schedule")
    public Result<List<TimetableView>> myTeachingSchedule(@RequestParam String semesterId,
                                                          @RequestParam(required = false) Integer week) {
        Actor actor = actor();
        return Result.ok(timetableService.teacherTimetable(actor.accountId(), semesterId, week));
    }

    private Actor actor() {
        AuthContext context = authContexts.getIfAvailable();
        if (context == null) {
            throw new BizException(ErrorCode.SYS_UNAVAILABLE_DEPENDENCY, "认证上下文尚未就绪，无法识别当前用户");
        }
        return context.requireActor();
    }
}
