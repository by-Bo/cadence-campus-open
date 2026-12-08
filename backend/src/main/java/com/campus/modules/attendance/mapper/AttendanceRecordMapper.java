package com.campus.modules.attendance.mapper;

import com.campus.modules.attendance.model.AttendanceRecord;
import com.campus.modules.attendance.model.AttendanceRecordRow;
import com.campus.modules.attendance.model.AttendanceStatisticsRow;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 考勤记录持久化（表 att_record）。
 */
@Mapper
public interface AttendanceRecordMapper {

    /** 任务创建时批量写入名单快照。 */
    int insertBatch(@Param("records") List<AttendanceRecord> records);

    AttendanceRecord selectById(@Param("id") String id);

    AttendanceRecord selectByTaskAndStudent(@Param("taskId") String taskId,
                                            @Param("studentId") String studentId);

    AttendanceRecord selectByTaskAndStudentForUpdate(@Param("taskId") String taskId,
                                                     @Param("studentId") String studentId);

    List<AttendanceRecord> selectByTaskId(@Param("taskId") String taskId);

    /** 已签到人数（PRESENT + LATE）；取消任务前确认没有已产生的签到。 */
    long countChecked(@Param("taskId") String taskId);

    /** 学生签到：仅当仍是"未签到"的 ABSENT 时落库，条件更新防并发覆盖。 */
    int updateCheckIn(@Param("id") String id,
                      @Param("status") String status,
                      @Param("checkedAt") LocalDateTime checkedAt,
                      @Param("updatedBy") String updatedBy);

    /** 教师人工更正：整行覆盖状态、签到时间、请假关联、来源与最近一次更正原因。 */
    int updateByCorrection(AttendanceRecord record);

    /** 关闭任务时把 ABSENT 同步为 LEAVE（仅当确有批准请假）。 */
    int updateToLeave(@Param("id") String id,
                      @Param("leaveId") String leaveId,
                      @Param("updatedBy") String updatedBy);

    AttendanceStatisticsRow selectStatistics(@Param("taskId") String taskId);

    AttendanceRecordRow selectViewById(@Param("taskId") String taskId,
                                       @Param("studentId") String studentId);

    List<AttendanceRecordRow> selectPage(@Param("taskId") String taskId,
                                         @Param("teachingClassId") String teachingClassId,
                                         @Param("studentNo") String studentNo,
                                         @Param("studentName") String studentName,
                                         @Param("status") String status,
                                         @Param("dateFrom") LocalDate dateFrom,
                                         @Param("dateTo") LocalDate dateTo,
                                         @Param("ownerTeacherId") String ownerTeacherId,
                                         @Param("offset") long offset,
                                         @Param("limit") int limit);

    long countPage(@Param("taskId") String taskId,
                   @Param("teachingClassId") String teachingClassId,
                   @Param("studentNo") String studentNo,
                   @Param("studentName") String studentName,
                   @Param("status") String status,
                   @Param("dateFrom") LocalDate dateFrom,
                   @Param("dateTo") LocalDate dateTo,
                   @Param("ownerTeacherId") String ownerTeacherId);
}
