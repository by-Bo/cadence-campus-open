package com.campus.framework.batch;

import com.campus.framework.batch.BatchImportService.RowIssue;
import java.util.List;

/**
 * 批处理业务处理器 SPI。
 *
 * <p>不同业务只需实现本接口并声明 {@link #bizType()}；框架负责 Excel 解析、表头通用校验、
 * 批次持久化、状态流转与事务边界，业务只负责"哪些行合法"和"确认时怎么写"。</p>
 */
public interface BatchRowHandler {

    /** 业务类型标识，例如 {@code SCORE_IMPORT}。 */
    String bizType();

    /**
     * 表头校验与列映射（文件级）。返回空表示通过。
     * 通用校验（空表头、重复表头）已由框架完成。
     */
    List<RowIssue> validateHeader(BatchContext context, List<String> headers);

    /**
     * 行级预检（可跨行校验，如学号重复）。每个输入行必须返回一个结果，顺序与输入一致。
     * 本阶段不得修改正式业务数据。
     */
    List<RowValidation> validateRows(BatchContext context, List<String> headers,
                                     List<BatchSheet.BatchSheetRow> rows);

    /**
     * 确认阶段的实际写入。必须重新校验业务状态；异常即整批回滚。
     * 本方法由框架在同一个数据库事务内调用。
     */
    CommitOutcome commit(BatchContext context, List<BatchAcceptedRow> rows);
}
