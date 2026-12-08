package com.campus.modules.academic.mapper;

import com.campus.modules.academic.model.Semester;
import java.util.List;
import java.time.LocalDate;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 学期持久化（表 acad_semester）。
 */
@Mapper
public interface SemesterMapper {

    List<Semester> selectPage(@Param("keyword") String keyword,
                              @Param("enabled") Boolean enabled,
                              @Param("offset") long offset,
                              @Param("limit") int limit);

    long countPage(@Param("keyword") String keyword,
                   @Param("enabled") Boolean enabled);

    @Select("SELECT id, semester_code, name, start_date, end_date, enabled, created_by, created_at, updated_by, updated_at FROM acad_semester WHERE enabled=TRUE AND start_date <= #{date} AND end_date >= #{date} ORDER BY start_date DESC, id LIMIT 1")
    Semester selectActiveOnDate(@Param("date") LocalDate date);

    Semester selectById(@Param("id") String id);

    long countByCode(@Param("semesterCode") String semesterCode,
                     @Param("excludeId") String excludeId);

    int insert(Semester semester);

    int update(Semester semester);
}
