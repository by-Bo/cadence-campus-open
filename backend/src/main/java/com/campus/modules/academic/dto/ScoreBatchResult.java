package com.campus.modules.academic.dto;

/**
 * 录入结果：本次写入的学生数、分项数，以及当前版本状态。
 */
public record ScoreBatchResult(String releaseId, String status, int savedStudents, int savedScores) {
}
