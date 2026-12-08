package com.campus.modules.academic.mapper;

import com.campus.modules.academic.model.ScoreRelease;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 成绩发布版本持久化（表 acad_score_release）。
 */
@Mapper
public interface ScoreReleaseMapper {

    /** 该教学班版本号最大的一条（DRAFT 或 PUBLISHED）。 */
    ScoreRelease selectLatest(@Param("teachingClassId") String teachingClassId);

    /** 该教学班已发布的版本（学生端可见的唯一来源）。 */
    ScoreRelease selectPublished(@Param("teachingClassId") String teachingClassId);

    ScoreRelease selectById(@Param("id") String id);

    int insert(ScoreRelease release);

    int markPublished(@Param("id") String id,
                      @Param("publishedAt") LocalDateTime publishedAt,
                      @Param("updatedBy") String updatedBy);
}
