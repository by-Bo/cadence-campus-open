package com.campus.modules.academic.mapper;

import com.campus.modules.academic.model.ScoreCorrection;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 成绩更正审计持久化（表 acad_score_correction）。
 */
@Mapper
public interface ScoreCorrectionMapper {

    int insert(ScoreCorrection correction);

    List<ScoreCorrection> selectByRecord(@Param("scoreRecordId") String scoreRecordId);

    List<ScoreCorrection> selectByReleaseAndStudent(@Param("releaseId") String releaseId,
                                                    @Param("studentId") String studentId);
}
