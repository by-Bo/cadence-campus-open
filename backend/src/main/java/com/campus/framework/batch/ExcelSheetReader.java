package com.campus.framework.batch;

import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Component;

/**
 * Excel 读取（Apache POI，经 easyexcel 传递依赖已在 classpath，无需新增依赖）。
 *
 * <p>只做"表 → 表头 + 文本单元格"的通用解析与文件级校验；业务列含义由 {@link BatchRowHandler} 解释。</p>
 */
@Component
public class ExcelSheetReader {

    /** 单文件最大数据行数（不含表头）。 */
    public static final int MAX_DATA_ROWS = 2000;
    private static final int MAX_HEADER_COLUMNS = 200;

    public BatchSheet read(InputStream source) {
        if (source == null) {
            throw fileError("EMPTY_FILE", "未收到文件内容");
        }
        try (InputStream in = source; Workbook workbook = WorkbookFactory.create(in)) {
            if (workbook.getNumberOfSheets() == 0) {
                throw fileError("EMPTY_WORKBOOK", "Excel 中没有工作表");
            }
            Sheet sheet = workbook.getSheetAt(0);
            DataFormatter formatter = new DataFormatter();
            List<BatchSheet.BatchSheetRow> dataRows = new ArrayList<>();
            List<String> headers = null;

            for (int i = sheet.getFirstRowNum(); i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                List<String> cells = readCells(row, formatter);
                if (cells.stream().allMatch(cell -> cell.isBlank())) {
                    continue;
                }
                if (headers == null) {
                    headers = cells;
                    continue;
                }
                dataRows.add(new BatchSheet.BatchSheetRow(row.getRowNum() + 1, cells));
            }

            if (headers == null) {
                throw fileError("EMPTY_FILE", "Excel 内容为空");
            }
            validateHeaderRow(headers);
            if (dataRows.isEmpty()) {
                throw fileError("NO_DATA_ROWS", "Excel 没有有效数据行");
            }
            if (dataRows.size() > MAX_DATA_ROWS) {
                throw fileError("TOO_MANY_ROWS",
                        "数据行数超过上限 " + MAX_DATA_ROWS + "，当前 " + dataRows.size());
            }
            return new BatchSheet(headers, dataRows);
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw fileError("UNSUPPORTED_FORMAT", "文件不是可解析的 Excel（.xlsx/.xls）：" + e.getClass().getSimpleName());
        }
    }

    private List<String> readCells(Row row, DataFormatter formatter) {
        List<String> cells = new ArrayList<>();
        if (row == null) {
            cells.add("");
            return cells;
        }
        int lastColumn = Math.min(row.getLastCellNum(), MAX_HEADER_COLUMNS);
        for (int c = 0; c < lastColumn; c++) {
            Cell cell = row.getCell(c);
            cells.add(cell == null ? "" : formatter.formatCellValue(cell).trim());
        }
        return cells;
    }

    private void validateHeaderRow(List<String> headers) {
        if (headers.isEmpty()) {
            throw fileError("HEADER_MISSING", "缺少表头");
        }
        Set<String> seen = new HashSet<>();
        List<String> duplicates = new ArrayList<>();
        for (int i = 0; i < headers.size(); i++) {
            String header = headers.get(i).trim();
            if (header.isEmpty()) {
                throw fileError("HEADER_BLANK", "第 " + (i + 1) + " 列表头为空");
            }
            String normalized = header.toLowerCase(Locale.ROOT);
            if (!seen.add(normalized)) {
                duplicates.add(header);
            }
        }
        if (!duplicates.isEmpty()) {
            throw fileError("HEADER_DUPLICATED", "表头重复：" + String.join("、", duplicates));
        }
    }

    private BizException fileError(String code, String message) {
        return new BizException(ErrorCode.PARAM_INVALID, "[" + code + "] " + message);
    }
}
