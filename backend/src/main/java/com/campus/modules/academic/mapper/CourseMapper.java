package com.campus.modules.academic.mapper;

import com.campus.modules.academic.model.Course;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 课程持久化（表 acad_course）。
 */
@Mapper
public interface CourseMapper {

    List<Course> selectPage(@Param("keyword") String keyword,
                            @Param("enabled") Boolean enabled,
                            @Param("offset") long offset,
                            @Param("limit") int limit);

    long countPage(@Param("keyword") String keyword,
                   @Param("enabled") Boolean enabled);

    Course selectById(@Param("id") String id);

    long countByCode(@Param("courseCode") String courseCode,
                     @Param("excludeId") String excludeId);

    int insert(Course course);

    int update(Course course);

    int updateEnabled(@Param("id") String id,
                      @Param("enabled") boolean enabled,
                      @Param("updatedBy") String updatedBy);

    /** 引用该课程的教学班数量（停用前置检查）。 */
    long countTeachingClasses(@Param("courseId") String courseId);
}
