package com.campus.framework.batch;

/**
 * 业务处理器在确认阶段的实际写入结果。
 *
 * @param importedRows       成功导入的业务行数
 * @param importedRecords    实际写入的明细记录数（如成绩分项条数）
 * @param overwrittenStudents 覆盖了已有未发布数据的行数（用于报告，不阻断）
 */
public record CommitOutcome(int importedRows, int importedRecords, int overwrittenStudents) {

    public static CommitOutcome of(int importedRows, int importedRecords) {
        return new CommitOutcome(importedRows, importedRecords, 0);
    }
}
