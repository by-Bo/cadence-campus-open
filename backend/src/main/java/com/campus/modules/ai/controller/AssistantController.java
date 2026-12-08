package com.campus.modules.ai.controller;

import com.campus.common.api.Result;
import com.campus.common.constant.CampusConstants;
import com.campus.framework.aop.RateLimit;
import com.campus.modules.ai.dto.AiModels.FeedbackInput;
import com.campus.modules.ai.dto.AssistantActionDtos.ActionConfirmRequest;
import com.campus.modules.ai.dto.AssistantActionDtos.PrepareActionRequest;
import com.campus.modules.ai.dto.AssistantQuery;
import com.campus.modules.ai.service.AiAdminService;
import com.campus.modules.ai.service.AssistantActionExecutor;
import com.campus.modules.ai.service.AssistantService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/mobile/assistant")
public class AssistantController {
    private final AssistantService assistant;
    private final AssistantActionExecutor actions;
    private final AiAdminService admin;

    public AssistantController(AssistantService assistant,
                               AssistantActionExecutor actions,
                               AiAdminService admin) {
        this.assistant = assistant;
        this.actions = actions;
        this.admin = admin;
    }

    @PostMapping("/query")
    @RateLimit(value = "assistant-query", permits = 20, seconds = 60)
    public Result<?> query(@Valid @RequestBody AssistantQuery input) {
        return Result.ok(assistant.query(input));
    }

    @PostMapping("/actions/prepare")
    @RateLimit(value = "assistant-action-prepare", permits = 25, seconds = 60)
    public Result<?> prepareAction(@RequestBody PrepareActionRequest input) {
        return Result.ok(actions.prepare(input));
    }

    @PostMapping("/actions/{ticket}/confirm")
    @RateLimit(value = "assistant-action-confirm", permits = 20, seconds = 60)
    public Result<?> confirmAction(@PathVariable String ticket,
                                   @RequestBody(required = false) ActionConfirmRequest input,
                                   @RequestHeader(value = CampusConstants.IDEMPOTENCY_HEADER, required = false) String idempotencyKey) {
        return Result.ok(actions.confirm(ticket, input, idempotencyKey));
    }

    @PostMapping("/actions/{ticket}/cancel")
    public Result<?> cancelAction(@PathVariable String ticket) {
        actions.cancel(ticket);
        return Result.ok(null);
    }

    @PostMapping("/feedback")
    public Result<?> feedback(@Valid @RequestBody FeedbackInput input) {
        admin.feedback(input);
        return Result.ok(null);
    }
}
