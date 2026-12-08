package com.campus.modules.activity.mapper;

import com.campus.modules.activity.model.ActivityRecord;
import com.campus.modules.activity.model.SignupRecord;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ActivityMapper {
    int insert(@Param("activity") ActivityRecord activity,
               @Param("actorId") String actorId);

    int update(@Param("activity") ActivityRecord activity,
               @Param("actorId") String actorId);

    ActivityRecord findById(@Param("activityId") String activityId,
                            @Param("accountId") String accountId);

    ActivityRecord lockById(@Param("activityId") String activityId);

    List<ActivityRecord> findPage(@Param("status") String status,
                                  @Param("from") LocalDateTime from,
                                  @Param("through") LocalDateTime through,
                                  @Param("accountId") String accountId,
                                  @Param("offset") long offset,
                                  @Param("size") int size);

    long countPage(@Param("status") String status,
                   @Param("from") LocalDateTime from,
                   @Param("through") LocalDateTime through);

    List<ActivityRecord> findMine(@Param("accountId") String accountId,
                                  @Param("offset") long offset,
                                  @Param("size") int size);

    long countMine(@Param("accountId") String accountId);

    int decrementQuota(@Param("activityId") String activityId,
                       @Param("version") int version);

    int incrementQuota(@Param("activityId") String activityId);

    int insertSignup(@Param("signup") SignupRecord signup,
                     @Param("actorId") String actorId);

    SignupRecord findActiveSignupForUpdate(@Param("activityId") String activityId,
                                           @Param("accountId") String accountId);

    SignupRecord findSignupForUpdate(@Param("signupId") String signupId);

    int cancelSignup(@Param("signupId") String signupId,
                     @Param("actorId") String actorId);

    int checkInSignup(@Param("signupId") String signupId,
                      @Param("checkedAt") LocalDateTime checkedAt,
                      @Param("actorId") String actorId);

    List<SignupRecord> findSignups(@Param("activityId") String activityId,
                                   @Param("status") String status,
                                   @Param("offset") long offset,
                                   @Param("size") int size);

    long countSignups(@Param("activityId") String activityId,
                      @Param("status") String status);

    List<SignupRecord> findSignupsForExport(@Param("activityId") String activityId);
}
