package com.campus.modules.feedback.controller;

import com.campus.common.api.ApiPaths;
import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.api.Result;
import com.campus.common.constant.CampusConstants;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.feedback.dto.FeedbackCreateRequest;
import com.campus.modules.feedback.dto.FeedbackNoteRequest;
import com.campus.modules.feedback.dto.FeedbackRateRequest;
import com.campus.modules.feedback.dto.FeedbackSummary;
import com.campus.modules.feedback.dto.FeedbackView;
import com.campus.modules.feedback.service.FeedbackService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** M33 / M34: submit and track personal feedback. */
@RestController
@RequestMapping(ApiPaths.MOBILE + "/feedbacks")
public class FeedbackMobileController {

    private final FeedbackService service;
    private final ObjectProvider<AuthContext> auth;

    public FeedbackMobileController(FeedbackService service, ObjectProvider<AuthContext> auth) {
        this.service = service;
        this.auth = auth;
    }

    @PostMapping
    public Result<FeedbackView> submit(
            @RequestHeader(value = CampusConstants.IDEMPOTENCY_HEADER, required = false) String idemKey,
            @RequestBody FeedbackCreateRequest request) {
        return Result.ok(service.submit(actor(), idemKey, request));
    }

    @GetMapping
    public Result<PageResult<FeedbackSummary>> page(@RequestParam(defaultValue = "1") int page,
                                                    @RequestParam(defaultValue = "20") int size,
                                                    @RequestParam(required = false) String status) {
        return Result.ok(service.ownPage(actor(), new PageQuery(page, size), status));
    }

    @GetMapping("/{id}")
    public Result<FeedbackView> detail(@PathVariable String id) {
        return Result.ok(service.ownView(actor(), id));
    }

    @PostMapping("/{id}/notes")
    public Result<FeedbackView> note(@PathVariable String id, @RequestBody FeedbackNoteRequest request) {
        return Result.ok(service.addNote(actor(), id, request == null ? null : request.note()));
    }

    @PostMapping("/{id}/rate")
    public Result<FeedbackView> rate(@PathVariable String id, @RequestBody FeedbackRateRequest request) {
        return Result.ok(service.rate(actor(), id, request));
    }

    @PostMapping("/{id}/close")
    public Result<FeedbackView> close(@PathVariable String id) {
        return Result.ok(service.studentClose(actor(), id));
    }

    private Actor actor() {
        AuthContext context = auth.getIfAvailable();
        if (context == null) throw new BizException(ErrorCode.AUTH_UNAUTHORIZED, "认证链尚未接入");
        return context.requireActor();
    }
}
