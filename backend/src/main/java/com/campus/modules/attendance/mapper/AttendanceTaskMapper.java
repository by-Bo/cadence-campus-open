package com.campus.modules.attendance.mapper;

import com.campus.modules.attendance.dto.AttendancePublishSession;
import com.campus.modules.attendance.model.AttendanceTask;
import com.campus.modules.attendance.model.AttendanceTaskRow;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 考勤任务持久化（表 att_task）。
 *
 * <p>只读联表访问 academic 的 acad_class_session / acad_teaching_class / acad_course /
 * acad_semester 与 identity 的 sys_account，用于校验与展示；不写入、不修改这些表。</p>
 */
@Mapper
public interface AttendanceTaskMapper {

    int insert(AttendanceTask task);

    AttendanceTask selectById(@Param("id") String id);

    /** 行锁读取任务：签到、关闭、取消、人工更正统一先锁任务行，串行化状态迁移。 */
    AttendanceTask selectByIdForUpdate(@Param("id") String id);

    AttendanceTaskRow selectDetail(@Param("id") String id);

    /**
     * 创建任务前的课次上下文：课次 + 教学班 + 学期 + 课程 + 教师。
     * 任务列（id/opens_at/...）为空。
     */
    AttendanceTaskRow selectSessionContext(@Param("classSessionId") String classSessionId);

    List<AttendancePublishSession> selectPublishableSessions(@Param("dateFrom") LocalDate dateFrom,
                                                               @Param("dateTo") LocalDate dateTo,
                                                               @Param("today") LocalDate today,
                                                               @Param("currentMinute") int currentMinute,
                                                               @Param("ownerTeacherId") String ownerTeacherId);

    long countTeachingClass(@Param("teachingClassId") String teachingClassId);

    long countBySessionId(@Param("classSessionId") String classSessionId);

    List<AttendanceTaskRow> selectPage(@Param("semesterId") String semesterId,
                                       @Param("teachingClassId") String teachingClassId,
                                       @Param("taskStatus") String taskStatus,
                                       @Param("dateFrom") LocalDate dateFrom,
                                       @Param("dateTo") LocalDate dateTo,
                                       @Param("ownerTeacherId") String ownerTeacherId,
                                       @Param("now") LocalDateTime now,
                                       @Param("offset") long offset,
                                       @Param("limit") int limit);

    long countPage(@Param("semesterId") String semesterId,
                   @Param("teachingClassId") String teachingClassId,
                   @Param("taskStatus") String taskStatus,
                   @Param("dateFrom") LocalDate dateFrom,
                   @Param("dateTo") LocalDate dateTo,
                   @Param("ownerTeacherId") String ownerTeacherId,
                   @Param("now") LocalDateTime now);

    /** 任务创建时的名单快照来源：教学班当前在册学生。 */
    List<String> selectRosterStudentIds(@Param("teachingClassId") String teachingClassId);

    AttendanceTaskRow selectStudentTask(@Param("taskId") String taskId,
                                        @Param("studentId") String studentId);

    List<AttendanceTaskRow> selectStudentTasks(@Param("studentId") String studentId,
                                               @Param("semesterId") String semesterId,
                                               @Param("courseId") String courseId,
                                               @Param("taskStatus") String taskStatus,
                                               @Param("dateFrom") LocalDate dateFrom,
                                               @Param("dateTo") LocalDate dateTo,
                                               @Param("now") LocalDateTime now,
                                               @Param("offset") long offset,
                                               @Param("limit") int limit);

    long countStudentTasks(@Param("studentId") String studentId,
                           @Param("semesterId") String semesterId,
                           @Param("courseId") String courseId,
                           @Param("taskStatus") String taskStatus,
                           @Param("dateFrom") LocalDate dateFrom,
                           @Param("dateTo") LocalDate dateTo,
                           @Param("now") LocalDateTime now);

    int updateToClosed(@Param("id") String id, @Param("updatedBy") String updatedBy);

    int updateToCancelled(@Param("id") String id,
                          @Param("reason") String reason,
                          @Param("updatedBy") String updatedBy);
}
