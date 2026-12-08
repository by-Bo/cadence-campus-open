package com.campus.modules.feedback.controller;

import com.campus.common.api.ApiPaths;
import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.api.Result;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.feedback.dto.FeedbackAssignRequest;
import com.campus.modules.feedback.dto.FeedbackNoteRequest;
import com.campus.modules.feedback.dto.FeedbackReplyRequest;
import com.campus.modules.feedback.dto.FeedbackSummary;
import com.campus.modules.feedback.dto.FeedbackView;
import com.campus.modules.feedback.service.FeedbackService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** A33: cross-department feedback handling queue. */
@RestController
@RequestMapping(ApiPaths.ADMIN + "/feedbacks")
public class FeedbackAdminController {

    private final FeedbackService service;
    private final ObjectProvider<AuthContext> auth;

    public FeedbackAdminController(FeedbackService service, ObjectProvider<AuthContext> auth) {
        this.service = service;
        this.auth = auth;
    }

    @GetMapping
    public Result<PageResult<FeedbackSummary>> page(@RequestParam(defaultValue = "1") int page,
                                                    @RequestParam(defaultValue = "20") int size,
                                                    @RequestParam(required = false) String status,
                                                    @RequestParam(required = false) String keyword) {
        return Result.ok(service.adminPage(actor(), new PageQuery(page, size), status, keyword));
    }

    @GetMapping("/{id}")
    public Result<FeedbackView> detail(@PathVariable String id) {
        return Result.ok(service.adminView(actor(), id));
    }

    @PostMapping("/{id}/assign")
    public Result<FeedbackView> assign(@PathVariable String id, @RequestBody(required = false) FeedbackAssignRequest request) {
        return Result.ok(service.assign(actor(), id, request));
    }

    @PostMapping("/{id}/reply")
    public Result<FeedbackView> reply(@PathVariable String id, @RequestBody FeedbackReplyRequest request) {
        return Result.ok(service.reply(actor(), id, request));
    }

    @PostMapping("/{id}/notes")
    public Result<FeedbackView> note(@PathVariable String id, @RequestBody FeedbackNoteRequest request) {
        return Result.ok(service.addHandlerNote(actor(), id, request == null ? null : request.note()));
    }

    @PostMapping("/{id}/close")
    public Result<FeedbackView> close(@PathVariable String id) {
        return Result.ok(service.adminClose(actor(), id));
    }

    private Actor actor() {
        AuthContext context = auth.getIfAvailable();
        if (context == null) throw new BizException(ErrorCode.AUTH_UNAUTHORIZED, "认证链尚未接入");
        return context.requireActor();
    }
}
