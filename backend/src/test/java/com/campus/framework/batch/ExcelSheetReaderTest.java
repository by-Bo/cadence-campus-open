package com.campus.framework.batch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.campus.common.exception.BizException;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Excel 通用解析与文件级校验（不连数据库）。
 */
class ExcelSheetReaderTest {

    private final ExcelSheetReader reader = new ExcelSheetReader();

    static byte[] workbook(List<List<String>> rows) throws IOException {
        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("scores");
            for (int r = 0; r < rows.size(); r++) {
                Row row = sheet.createRow(r);
                List<String> cells = rows.get(r);
                for (int c = 0; c < cells.size(); c++) {
                    row.createCell(c).setCellValue(cells.get(c));
                }
            }
            workbook.write(out);
            return out.toByteArray();
        }
    }

    private BatchSheet read(byte[] content) {
        return reader.read(new ByteArrayInputStream(content));
    }

    @Test
    @DisplayName("正常 Excel：表头与数据行解析正确，行号为 Excel 1 基行号")
    void parsesValidSheet() throws IOException {
        byte[] content = workbook(List.of(
                List.of("studentNo", "studentName", "MID", "FINAL"),
                List.of("2024B101", "学生一", "85", "90"),
                List.of("2024B102", "学生二", "78.5", "88")));

        BatchSheet sheet = read(content);

        assertThat(sheet.headers()).containsExactly("studentNo", "studentName", "MID", "FINAL");
        assertThat(sheet.rows()).hasSize(2);
        assertThat(sheet.rows().get(0).rowNo()).isEqualTo(2);
        assertThat(sheet.rows().get(1).rowNo()).isEqualTo(3);
        assertThat(sheet.rows().get(1).cell(2)).isEqualTo("78.5");
    }

    @Test
    @DisplayName("空文件被拒绝")
    void rejectsEmptyFile() {
        assertThatThrownBy(() -> read(new byte[0]))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("UNSUPPORTED_FORMAT");
    }

    @Test
    @DisplayName("非 Excel 文件被拒绝")
    void rejectsNonExcel() {
        byte[] text = "studentNo,studentName\n2024B101,学生一".getBytes();
        assertThatThrownBy(() -> read(text))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("UNSUPPORTED_FORMAT");
    }

    @Test
    @DisplayName("缺少数据行被拒绝")
    void rejectsNoDataRows() throws IOException {
        byte[] content = workbook(List.of(List.of("studentNo", "studentName", "MID")));
        assertThatThrownBy(() -> read(content))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("NO_DATA_ROWS");
    }

    @Test
    @DisplayName("重复表头被拒绝")
    void rejectsDuplicatedHeader() throws IOException {
        byte[] content = workbook(List.of(
                List.of("studentNo", "studentName", "MID", "mid"),
                List.of("2024B101", "学生一", "85", "90")));
        assertThatThrownBy(() -> read(content))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("HEADER_DUPLICATED");
    }

    @Test
    @DisplayName("空表头被拒绝")
    void rejectsBlankHeader() throws IOException {
        byte[] content = workbook(List.of(
                List.of("studentNo", "", "MID"),
                List.of("2024B101", "学生一", "85")));
        assertThatThrownBy(() -> read(content))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("HEADER_BLANK");
    }

    @Test
    @DisplayName("数据行超过上限被拒绝")
    void rejectsTooManyRows() throws IOException {
        List<List<String>> rows = new ArrayList<>();
        rows.add(List.of("studentNo", "studentName", "MID"));
        for (int i = 0; i < ExcelSheetReader.MAX_DATA_ROWS + 1; i++) {
            rows.add(List.of("2024B" + i, "学生" + i, "80"));
        }

        byte[] content = workbook(rows);

        assertThatThrownBy(() -> read(content))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("TOO_MANY_ROWS");
    }
}
