package com.campus.modules.academic.mapper;

import com.campus.modules.academic.model.EnrollmentStudent;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 教学班学生名单持久化（表 acad_enrollment）。
 *
 * <p>名单只保存"当前有效关系"，移出即删除行；成绩与考勤不通过本表外键关联，
 * 因此删除名单不会级联影响历史数据。</p>
 */
@Mapper
public interface EnrollmentMapper {

    List<EnrollmentStudent> selectStudents(@Param("teachingClassId") String teachingClassId,
                                           @Param("keyword") String keyword,
                                           @Param("offset") long offset,
                                           @Param("limit") int limit);

    long countStudents(@Param("teachingClassId") String teachingClassId,
                       @Param("keyword") String keyword);

    long countByClass(@Param("teachingClassId") String teachingClassId);

    long countByStudent(@Param("teachingClassId") String teachingClassId,
                        @Param("studentId") String studentId);

    int insert(@Param("id") String id,
               @Param("teachingClassId") String teachingClassId,
               @Param("studentId") String studentId,
               @Param("createdBy") String createdBy);

    int deleteByStudent(@Param("teachingClassId") String teachingClassId,
                        @Param("studentId") String studentId);

    /** 在给定 ID 中，返回"存在且启用"的账号 ID。 */
    List<String> selectEnabledAccountIds(@Param("ids") List<String> ids);

    /** 在给定 ID 中，返回已在本教学班名单内的学生 ID。 */
    List<String> selectEnrolledStudentIds(@Param("teachingClassId") String teachingClassId,
                                         @Param("ids") List<String> ids);

    /** 教学班全部在册学生 ID（成绩发布前的完整性检查用）。 */
    List<String> selectStudentIdsOfClass(@Param("teachingClassId") String teachingClassId);
}
