package com.campus.framework.batch;

import java.util.List;

/**
 * 解析后的工作表：表头 + 数据行（行号为 Excel 中的 1 基行号，数据行从 2 开始）。
 */
public record BatchSheet(List<String> headers, List<BatchSheetRow> rows) {

    public BatchSheet {
        headers = List.copyOf(headers);
        rows = List.copyOf(rows);
    }

    public record BatchSheetRow(int rowNo, List<String> cells) {

        public BatchSheetRow {
            cells = List.copyOf(cells);
        }

        /** 按列下标取值，越界返回空串。 */
        public String cell(int index) {
            if (index < 0 || index >= cells.size()) {
                return "";
            }
            String value = cells.get(index);
            return value == null ? "" : value;
        }
    }
}
