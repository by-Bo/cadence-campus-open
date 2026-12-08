package com.campus.modules.academic.mapper;

import com.campus.modules.academic.model.TeachingClass;
import com.campus.modules.academic.model.TeachingClassSummary;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 教学班持久化（表 acad_teaching_class）。
 */
@Mapper
public interface TeachingClassMapper {

    List<TeachingClassSummary> selectPage(@Param("semesterId") String semesterId,
                                          @Param("courseId") String courseId,
                                          @Param("keyword") String keyword,
                                          @Param("offset") long offset,
                                          @Param("limit") int limit);

    long countPage(@Param("semesterId") String semesterId,
                   @Param("courseId") String courseId,
                   @Param("keyword") String keyword);

    /** 列表/详情用：带学期、课程、教师与在册人数。 */
    TeachingClassSummary selectSummaryById(@Param("id") String id);

    TeachingClass selectById(@Param("id") String id);

    TeachingClassSummary selectSummaryBySemesterAndCode(@Param("semesterId") String semesterId,
                                                        @Param("classCode") String classCode);

    List<TeachingClassSummary> selectByTeacherAndSemester(@Param("teacherId") String teacherId,
                                                          @Param("semesterId") String semesterId);

    /**
     * 行级锁读取教学班，用于名单变更时串行化"查人数 → 加人"。
     * MySQL 与 H2(MODE=MySQL) 均支持 {@code SELECT ... FOR UPDATE}。
     */
    TeachingClass selectForUpdate(@Param("id") String id);

    long countByCode(@Param("semesterId") String semesterId,
                     @Param("classCode") String classCode,
                     @Param("excludeId") String excludeId);

    int insert(TeachingClass teachingClass);

    int update(TeachingClass teachingClass);

    /**
     * 教师账号存在且启用时返回 1。
     * 身份主数据由成员 1 负责，本模块只做只读存在性校验，不写入、不建表。
     */
    long countEnabledAccount(@Param("id") String id);
}
