package com.campus.modules.academic.mapper;

import com.campus.modules.academic.model.MyScoreRow;
import com.campus.modules.academic.model.ScoreRecord;
import java.math.BigDecimal;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 成绩记录持久化（表 acad_score_record）。
 */
@Mapper
public interface ScoreRecordMapper {

    List<ScoreRecord> selectByRelease(@Param("releaseId") String releaseId);

    List<ScoreRecord> selectByReleaseAndStudents(@Param("releaseId") String releaseId,
                                                 @Param("studentIds") List<String> studentIds);

    ScoreRecord selectByKey(@Param("releaseId") String releaseId,
                            @Param("studentId") String studentId,
                            @Param("scoreItemId") String scoreItemId);

    ScoreRecord selectById(@Param("id") String id);

    long countByItem(@Param("scoreItemId") String scoreItemId);

    /** 该分项已录入成绩的最大值（用于修改分项满分时的一致性校验）。 */
    BigDecimal maxScoreOfItem(@Param("scoreItemId") String scoreItemId);

    /** 给定学生中，已有未发布（DRAFT）成绩的学生 ID（导入覆盖提示用）。 */
    List<String> selectStudentsWithDraftScores(@Param("teachingClassId") String teachingClassId,
                                               @Param("studentIds") List<String> studentIds);

    int insert(ScoreRecord record);

    int updateScore(@Param("id") String id,
                    @Param("score") BigDecimal score,
                    @Param("updatedBy") String updatedBy);

    /**
     * 学生端：只取 status = PUBLISHED 的发布版本下的分项成绩。
     */
    List<MyScoreRow> selectPublishedByStudent(@Param("studentId") String studentId,
                                              @Param("semesterId") String semesterId,
                                              @Param("teachingClassId") String teachingClassId);
}
