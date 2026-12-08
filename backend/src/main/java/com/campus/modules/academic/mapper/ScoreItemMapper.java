package com.campus.modules.academic.mapper;

import com.campus.modules.academic.model.ScoreItem;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 成绩分项持久化（表 acad_score_item）。
 */
@Mapper
public interface ScoreItemMapper {

    List<ScoreItem> selectByClass(@Param("teachingClassId") String teachingClassId);

    ScoreItem selectById(@Param("id") String id);

    ScoreItem selectByIdInClass(@Param("id") String id,
                                @Param("teachingClassId") String teachingClassId);

    long countByCode(@Param("teachingClassId") String teachingClassId,
                     @Param("itemCode") String itemCode,
                     @Param("excludeId") String excludeId);

    long countByName(@Param("teachingClassId") String teachingClassId,
                     @Param("itemName") String itemName,
                     @Param("excludeId") String excludeId);

    Integer maxSortOrder(@Param("teachingClassId") String teachingClassId);

    int insert(ScoreItem item);

    int update(ScoreItem item);

    int deleteById(@Param("id") String id);
}
