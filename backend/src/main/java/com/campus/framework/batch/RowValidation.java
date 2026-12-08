package com.campus.framework.batch;

import java.util.List;

/**
 * 行级预检结果：错误（阻断确认）、提醒（不阻断）、业务键，以及标准化后的业务数据。
 *
 * <p>{@code businessKey} 是该行在业务上的自然键（成绩导入为学号），落库到
 * {@code sys_import_batch_row.business_key} 便于展示与排查；
 * {@code normalizedJson} 会持久化，确认时重新读取并二次校验。</p>
 */
public record RowValidation(int rowNo, String businessKey,
                            List<BatchImportService.RowIssue> issues,
                            List<BatchImportService.RowIssue> warnings,
                            String normalizedJson) {

    public RowValidation {
        issues = issues == null ? List.of() : List.copyOf(issues);
        warnings = warnings == null ? List.of() : List.copyOf(warnings);
    }

    public static RowValidation ok(int rowNo, String businessKey, String normalizedJson) {
        return new RowValidation(rowNo, businessKey, List.of(), List.of(), normalizedJson);
    }

    public static RowValidation failed(int rowNo, String businessKey,
                                       List<BatchImportService.RowIssue> issues) {
        return new RowValidation(rowNo, businessKey, issues, List.of(), null);
    }

    public boolean valid() {
        return issues.isEmpty();
    }
}
