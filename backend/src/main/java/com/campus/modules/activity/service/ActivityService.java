package com.campus.modules.activity.service;

import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.activity.dto.ActivityExportView;
import com.campus.modules.activity.dto.ActivityRequest;
import com.campus.modules.activity.dto.ActivityView;
import com.campus.modules.activity.dto.MyActivityView;
import com.campus.modules.activity.dto.SignupView;
import java.time.LocalDate;

public interface ActivityService {
    PageResult<ActivityView> mobileActivities(PageQuery page, LocalDate date, Actor actor);

    ActivityView mobileActivity(String activityId, Actor actor);

    PageResult<MyActivityView> myActivities(PageQuery page, Actor actor);

    SignupView signup(String activityId, String idempotencyKey);

    SignupView cancelSignup(String activityId, String idempotencyKey);

    PageResult<ActivityView> adminActivities(PageQuery page, String status, Actor actor);

    ActivityView adminActivity(String activityId, Actor actor);

    ActivityView create(ActivityRequest request, Actor actor);

    ActivityView update(String activityId, ActivityRequest request, Actor actor);

    PageResult<SignupView> signups(String activityId, PageQuery page, String status, Actor actor);

    SignupView checkIn(String activityId, String signupId, String idempotencyKey);

    ActivityExportView exportSignups(String activityId, Actor actor);
}
