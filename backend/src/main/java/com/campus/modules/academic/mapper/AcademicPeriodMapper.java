package com.campus.modules.academic.mapper;

import com.campus.modules.academic.model.AcademicPeriod;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 节次持久化（表 acad_period）。
 */
@Mapper
public interface AcademicPeriodMapper {

    List<AcademicPeriod> selectBySemester(@Param("semesterId") String semesterId);

    AcademicPeriod selectById(@Param("id") String id);

    long countByPeriodNo(@Param("semesterId") String semesterId,
                         @Param("periodNo") int periodNo,
                         @Param("excludeId") String excludeId);

    int insert(AcademicPeriod period);

    int update(AcademicPeriod period);

    int deleteById(@Param("id") String id);

    /**
     * 统计该学期下已有的课次数量（经教学班关联）。
     * 用于节次删除前的引用判定：当前课次不记录 period_id，故以学期维度做保守判定。
     */
    long countClassSessionsOfSemester(@Param("semesterId") String semesterId);
}
