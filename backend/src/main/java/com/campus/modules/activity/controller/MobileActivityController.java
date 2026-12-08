package com.campus.modules.activity.controller;

import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.api.Result;
import com.campus.common.constant.CampusConstants;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.activity.dto.ActivityView;
import com.campus.modules.activity.dto.MyActivityView;
import com.campus.modules.activity.dto.SignupView;
import com.campus.modules.activity.service.ActivityActorResolver;
import com.campus.modules.activity.service.ActivityService;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/mobile")
public class MobileActivityController {
    private final ActivityService activities;
    private final ActivityActorResolver actors;

    public MobileActivityController(ActivityService activities, ActivityActorResolver actors) {
        this.activities = activities;
        this.actors = actors;
    }

    @GetMapping("/activities")
    public Result<PageResult<ActivityView>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        Actor actor = actors.requireActor();
        return Result.ok(activities.mobileActivities(new PageQuery(page, size), date, actor));
    }

    @GetMapping("/activities/{activityId}")
    public Result<ActivityView> detail(@PathVariable String activityId) {
        return Result.ok(activities.mobileActivity(activityId, actors.requireActor()));
    }

    @GetMapping("/my-activities")
    public Result<PageResult<MyActivityView>> mine(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        Actor actor = actors.requireActor();
        return Result.ok(activities.myActivities(new PageQuery(page, size), actor));
    }

    @PostMapping("/activities/{activityId}/signup")
    public Result<SignupView> signup(
            @PathVariable String activityId,
            @RequestHeader(CampusConstants.IDEMPOTENCY_HEADER) String idempotencyKey) {
        return Result.ok(activities.signup(activityId, idempotencyKey));
    }

    @PostMapping("/activities/{activityId}/signup/cancel")
    public Result<SignupView> cancel(
            @PathVariable String activityId,
            @RequestHeader(CampusConstants.IDEMPOTENCY_HEADER) String idempotencyKey) {
        return Result.ok(activities.cancelSignup(activityId, idempotencyKey));
    }
}
