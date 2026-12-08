package com.campus.modules.academic.mapper;

import com.campus.modules.academic.model.ClassSession;
import com.campus.modules.academic.model.ScheduleRow;
import java.time.LocalDate;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 排课持久化（表 acad_class_session）。
 */
@Mapper
public interface ScheduleMapper {

    List<ScheduleRow> selectPage(@Param("semesterId") String semesterId,
                                 @Param("teachingClassId") String teachingClassId,
                                 @Param("courseId") String courseId,
                                 @Param("teacherId") String teacherId,
                                 @Param("roomId") String roomId,
                                 @Param("dates") List<LocalDate> dates,
                                 @Param("dateFrom") LocalDate dateFrom,
                                 @Param("dateTo") LocalDate dateTo,
                                 @Param("offset") long offset,
                                 @Param("limit") int limit);

    long countPage(@Param("semesterId") String semesterId,
                   @Param("teachingClassId") String teachingClassId,
                   @Param("courseId") String courseId,
                   @Param("teacherId") String teacherId,
                   @Param("roomId") String roomId,
                   @Param("dates") List<LocalDate> dates,
                   @Param("dateFrom") LocalDate dateFrom,
                   @Param("dateTo") LocalDate dateTo);

    ScheduleRow selectDetail(@Param("id") String id);

    ClassSession selectById(@Param("id") String id);

    @Select("SELECT id FROM acad_class_session WHERE id = #{id} FOR UPDATE")
    String lockById(@Param("id") String id);

    /**
     * 冲突查询：同一批候选日期上、时间区间重叠、且命中指定维度资源的既有课次。
     *
     * @param dimension TEACHER / ROOM / CLASS
     */
    List<ScheduleRow> selectConflicts(@Param("dimension") String dimension,
                                      @Param("resourceId") String resourceId,
                                      @Param("dates") List<LocalDate> dates,
                                      @Param("startMinute") int startMinute,
                                      @Param("endMinute") int endMinute,
                                      @Param("excludeId") String excludeId);

    /** 学生课表：仅返回该学生名单内教学班的课次。 */
    List<ScheduleRow> selectStudentTimetable(@Param("studentId") String studentId,
                                             @Param("semesterId") String semesterId,
                                             @Param("dates") List<LocalDate> dates,
                                             @Param("dateFrom") LocalDate dateFrom,
                                             @Param("dateTo") LocalDate dateTo);

    /** 教师课表：仅返回该教师任教教学班的课次。 */
    List<ScheduleRow> selectTeacherTimetable(@Param("teacherId") String teacherId,
                                             @Param("semesterId") String semesterId,
                                             @Param("dates") List<LocalDate> dates,
                                             @Param("dateFrom") LocalDate dateFrom,
                                             @Param("dateTo") LocalDate dateTo);

    /**
     * 教室引用解析：接受空间主键 id 或空间编码 space_code，返回启用且为 ROOM 的空间 id。
     * 空间主数据归属成员 1，本模块只做只读校验。
     */
    String selectRoomSpaceId(@Param("roomRef") String roomRef);

    int insert(ClassSession session);

    int update(ClassSession session);

    int deleteById(@Param("id") String id);
}
