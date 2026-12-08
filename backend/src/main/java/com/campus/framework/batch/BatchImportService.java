package com.campus.framework.batch;

import com.campus.framework.security.AuthContext.Actor;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 通用批处理契约：Excel 上传 → 预检 → 预检暂存 → 确认导入（整批原子）。
 *
 * <p>业务差异由 {@link BatchRowHandler} 承担；本接口只负责编排、持久化与事务边界。
 * 预检结果落库（{@code sys_import_batch} + {@code sys_import_batch_row}），
 * 因此应用重启后仍可确认，不依赖内存。</p>
 */
public interface BatchImportService {

    /** 兼容入口：无文件名、无业务上下文。 */
    Preview validate(String bizType, InputStream source, Actor actor);

    /** 带业务上下文的预检（如 SCORE_IMPORT 需要 teachingClassId）。 */
    Preview validate(String bizType, String fileName, Map<String, String> context,
                     InputStream source, Actor actor);

    /**
     * 确认导入：仅 PREVIEW、且无错误的批次可确认；整批一个事务。
     *
     * <p>返回类型由 {@code void} 扩展为 {@link Confirmation}，原有"按语句调用"的写法仍然兼容。</p>
     */
    Confirmation confirm(String batchId, Actor actor);

    /** 批次详情（含错误明细），确认后仍可读取。 */
    BatchDetail detail(String batchId);

    /**
     * 单条问题。
     *
     * @param row    Excel 行号（1 基，表头为 1）；文件级问题为 0
     * @param field  出问题的列名或字段名
     * @param code   稳定的错误代码，便于前端本地化
     * @param rawValue 原始值（可能为空）
     */
    record RowIssue(int row, String field, String message, String code, String rawValue) {
    }

    /**
     * 预检结果。
     *
     * @param rows      总数据行数（与 {@code totalRows} 一致，保留原字段名以兼容）
     * @param issues    阻断确认的错误
     * @param warnings  不阻断的提醒（如"将覆盖已有未发布成绩"）
     */
    record Preview(String batchId, int rows, List<RowIssue> issues, String bizType, String status,
                   int totalRows, int validRows, int invalidRows, boolean canConfirm,
                   List<RowIssue> warnings, int overwriteStudents) {
    }

    /** 确认结果。 */
    record Confirmation(String batchId, String status, int importedRows, int importedRecords,
                        int overwriteStudents, String failureSummary) {
    }

    /** 批次详情。 */
    record BatchDetail(String batchId, String bizType, String status, String fileName,
                       Map<String, String> context, int totalRows, int validRows, int invalidRows,
                       LocalDateTime createdAt, LocalDateTime confirmedAt, String confirmedBy,
                       String failureSummary, List<RowIssue> issues) {
    }
}
