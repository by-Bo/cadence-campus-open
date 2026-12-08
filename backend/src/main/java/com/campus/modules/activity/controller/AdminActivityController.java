package com.campus.modules.activity.controller;

import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.api.Result;
import com.campus.common.constant.CampusConstants;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.activity.dto.ActivityExportView;
import com.campus.modules.activity.dto.ActivityRequest;
import com.campus.modules.activity.dto.ActivityView;
import com.campus.modules.activity.dto.SignupView;
import com.campus.modules.activity.service.ActivityActorResolver;
import com.campus.modules.activity.service.ActivityService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/activities")
public class AdminActivityController {
    private final ActivityService activities;
    private final ActivityActorResolver actors;

    public AdminActivityController(ActivityService activities, ActivityActorResolver actors) {
        this.activities = activities;
        this.actors = actors;
    }

    @GetMapping
    public Result<PageResult<ActivityView>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String status) {
        Actor actor = actors.requireActor();
        return Result.ok(activities.adminActivities(new PageQuery(page, size), status, actor));
    }

    @PostMapping
    public Result<ActivityView> create(@Valid @RequestBody ActivityRequest request) {
        return Result.ok(activities.create(request, actors.requireActor()));
    }

    @GetMapping("/{activityId}")
    public Result<ActivityView> detail(@PathVariable String activityId) {
        return Result.ok(activities.adminActivity(activityId, actors.requireActor()));
    }

    @PutMapping("/{activityId}")
    public Result<ActivityView> update(
            @PathVariable String activityId,
            @Valid @RequestBody ActivityRequest request) {
        return Result.ok(activities.update(activityId, request, actors.requireActor()));
    }

    @GetMapping("/{activityId}/signups")
    public Result<PageResult<SignupView>> signups(
            @PathVariable String activityId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String status) {
        Actor actor = actors.requireActor();
        return Result.ok(activities.signups(
                activityId, new PageQuery(page, size), status, actor));
    }

    @PostMapping("/{activityId}/signups/{signupId}/check-in")
    public Result<SignupView> checkIn(
            @PathVariable String activityId,
            @PathVariable String signupId,
            @RequestHeader(CampusConstants.IDEMPOTENCY_HEADER) String idempotencyKey) {
        return Result.ok(activities.checkIn(activityId, signupId, idempotencyKey));
    }

    @GetMapping("/{activityId}/signups/export")
    public Result<ActivityExportView> export(@PathVariable String activityId) {
        return Result.ok(activities.exportSignups(activityId, actors.requireActor()));
    }
}
