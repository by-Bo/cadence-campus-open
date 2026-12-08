package com.campus.modules.academic.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.exception.BizException;
import com.campus.framework.batch.BatchImportService;
import com.campus.framework.batch.BatchImportService.BatchDetail;
import com.campus.framework.batch.BatchImportService.Confirmation;
import com.campus.framework.batch.BatchImportService.Preview;
import com.campus.framework.batch.BatchImportService.RowIssue;
import com.campus.framework.batch.BatchStatus;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.framework.batch.mapper.BatchMapper;


import com.campus.modules.academic.dto.ScoreEntryRequest;
import com.campus.modules.academic.dto.ScoreItemRequest;
import com.campus.modules.academic.dto.ScoreItemView;
import com.campus.modules.academic.dto.ScoreRosterView;
import com.campus.modules.academic.dto.ScoreValue;
import com.campus.modules.academic.mapper.CourseMapper;
import com.campus.modules.academic.mapper.EnrollmentMapper;
import com.campus.modules.academic.mapper.ScoreRecordMapper;
import com.campus.modules.academic.mapper.SemesterMapper;
import com.campus.modules.academic.mapper.TeachingClassMapper;
import com.campus.modules.academic.model.Course;
import com.campus.modules.academic.model.Semester;
import com.campus.modules.academic.model.TeachingClass;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

/**
 * 成绩 Excel 导入：预检、预检暂存、确认导入、整批回滚（H2，MODE=MySQL，真实 SQL）。
 */
@SpringBootTest
@ActiveProfiles("test")
class BatchScoreImportIntegrationTest {

    private static final String ACTOR_ID = "b1-tester";
    private static final Actor ACTOR = new Actor(ACTOR_ID, "academic", "s-1", List.of(), Set.of());

    private static final String SEM = "sem-b1";
    private static final String CRS = "crs-b1";
    private static final String TC = "tc-b1";
    private static final String T1 = "t-b1";
    private static final String S1 = "s-b1-1";
    private static final String S2 = "s-b1-2";
    private static final String S3 = "s-b1-3";
    private static final String NO_1 = "2024B101";
    private static final String NO_2 = "2024B102";
    private static final String NO_3 = "2024B103";
    private static final String HEADER_MID = "MID";
    private static final String HEADER_FINAL = "FINAL";

    @Autowired
    private BatchImportService batchImportService;

    @Autowired
    private BatchMapper batchMapper;

    @Autowired
    private ScoreItemService scoreItemService;

    @Autowired
    private ScoreEntryService scoreEntryService;

    @Autowired
    private ScoreReleaseService scoreReleaseService;

    @Autowired
    private ScoreRecordMapper scoreRecordMapper;

    @Autowired
    private SemesterMapper semesterMapper;

    @Autowired
    private CourseMapper courseMapper;

    @Autowired
    private TeachingClassMapper teachingClassMapper;

    @Autowired
    private EnrollmentMapper enrollmentMapper;

    @Autowired
    private JdbcTemplate jdbc;

    private ScoreItemView midItem;
    private ScoreItemView finalItem;

    @BeforeEach
    void seed() {
        cleanup();
        insertAccount(ACTOR_ID, "B1TEST", "B1 测试员");
        insertAccount(T1, "TB1001", "B1 教师");
        insertAccount(S1, NO_1, "学生一");
        insertAccount(S2, NO_2, "学生二");
        insertAccount(S3, NO_3, "学生三");

        Semester semester = new Semester();
        semester.setId(SEM);
        semester.setSemesterCode("B1-TEST-1");
        semester.setName("B1 测试学期");
        semester.setStartDate(LocalDate.of(2026, 9, 7));
        semester.setEndDate(LocalDate.of(2027, 1, 10));
        semester.setEnabled(true);
        semesterMapper.insert(semester);

        Course course = new Course();
        course.setId(CRS);
        course.setCourseCode("B1C101");
        course.setName("B1 测试课程");
        course.setCredits(new BigDecimal("3.00"));
        course.setEnabled(true);
        courseMapper.insert(course);

        TeachingClass teachingClass = new TeachingClass();
        teachingClass.setId(TC);
        teachingClass.setSemesterId(SEM);
        teachingClass.setCourseId(CRS);
        teachingClass.setTeacherId(T1);
        teachingClass.setClassCode("B1C101-01");
        teachingClass.setCapacity(40);
        teachingClassMapper.insert(teachingClass);

        enrollmentMapper.insert("enr-b1-1", TC, S1, "test");
        enrollmentMapper.insert("enr-b1-2", TC, S2, "test");

        midItem = addItem(HEADER_MID, "30");
        finalItem = addItem(HEADER_FINAL, "70");
    }

    @AfterEach
    void tearDown() {
        cleanup();
    }

    private void cleanup() {
        jdbc.update("DELETE FROM sys_import_batch_row WHERE batch_id IN "
                + "(SELECT id FROM sys_import_batch WHERE operator_id = ?)", ACTOR_ID);
        jdbc.update("DELETE FROM sys_import_batch WHERE operator_id = ?", ACTOR_ID);
        jdbc.update("DELETE FROM acad_score_correction WHERE score_record_id IN "
                + "(SELECT id FROM acad_score_record WHERE release_id IN "
                + "(SELECT id FROM acad_score_release WHERE teaching_class_id = ?))", TC);
        jdbc.update("DELETE FROM acad_score_record WHERE release_id IN "
                + "(SELECT id FROM acad_score_release WHERE teaching_class_id = ?)", TC);
        jdbc.update("DELETE FROM acad_score_release WHERE teaching_class_id = ?", TC);
        jdbc.update("DELETE FROM acad_score_item WHERE teaching_class_id = ?", TC);
        jdbc.update("DELETE FROM acad_enrollment WHERE teaching_class_id = ?", TC);
        jdbc.update("DELETE FROM acad_teaching_class WHERE id = ?", TC);
        jdbc.update("DELETE FROM acad_course WHERE id = ?", CRS);
        jdbc.update("DELETE FROM acad_semester WHERE id = ?", SEM);
        jdbc.update("DELETE FROM sys_account WHERE id IN (?,?,?,?,?)", ACTOR_ID, T1, S1, S2, S3);
    }

    // ------------------------------------------------------------------ 文件与表头

    @Test
    @DisplayName("全部合法数据：预检通过且批次与预检行落库")
    void previewsValidFile() {
        Preview preview = preview(validFile());

        assertThat(preview.canConfirm()).isTrue();
        assertThat(preview.totalRows()).isEqualTo(2);
        assertThat(preview.validRows()).isEqualTo(2);
        assertThat(preview.invalidRows()).isZero();
        assertThat(preview.issues()).isEmpty();
        assertThat(preview.status()).isEqualTo(BatchStatus.PREVIEW);
        assertThat(preview.bizType()).isEqualTo(ScoreImportHandler.BIZ_TYPE);
        assertThat(preview.batchId()).isNotBlank();
        assertThat(batchMapper.countRows(preview.batchId())).isEqualTo(2);
    }

    @Test
    @DisplayName("未知成绩分项列被拒绝")
    void rejectsUnknownScoreItemColumn() {
        Preview preview = preview(file(
                new String[]{"studentNo", "studentName", HEADER_MID, "UNKNOWN"},
                new String[]{NO_1, "学生一", "85", "90"}));

        assertThat(preview.canConfirm()).isFalse();
        assertThat(codes(preview.issues())).contains("UNKNOWN_SCORE_ITEM");
    }

    @Test
    @DisplayName("缺少必需列被拒绝")
    void rejectsMissingRequiredColumns() {
        Preview preview = preview(file(
                new String[]{"studentId", "studentName", HEADER_MID},
                new String[]{NO_1, "学生一", "85"}));

        assertThat(preview.canConfirm()).isFalse();
        assertThat(codes(preview.issues())).contains("HEADER_REQUIRED_COLUMN");
        assertThat(preview.invalidRows()).isEqualTo(1);
    }

    @Test
    @DisplayName("教学班没有成绩分项时拒绝")
    void rejectsWhenNoScoreItems() {
        scoreItemService.delete(TC, midItem.id(), ACTOR);
        scoreItemService.delete(TC, finalItem.id(), ACTOR);

        Preview preview = preview(validFile());

        assertThat(preview.canConfirm()).isFalse();
        assertThat(codes(preview.issues())).contains("NO_SCORE_ITEMS");
    }

    @Test
    @DisplayName("成绩已发布时拒绝导入")
    void rejectsWhenScoresPublished() {
        publishAll();

        Preview preview = preview(validFile());

        assertThat(preview.canConfirm()).isFalse();
        assertThat(codes(preview.issues())).contains("CLASS_PUBLISHED");

    }

    // ------------------------------------------------------------------ 行级预检

    @Test
    @DisplayName("学生不存在")
    void rejectsUnknownStudent() {
        Preview preview = preview(file(header(), new String[]{"99999999", "查无此人", "80", "90"}));

        assertThat(codes(preview.issues())).contains("E_STUDENT_NOT_FOUND");
        assertThat(preview.canConfirm()).isFalse();
    }

    @Test
    @DisplayName("学生不属于教学班")
    void rejectsStudentNotEnrolled() {
        Preview preview = preview(file(header(), new String[]{NO_3, "学生三", "80", "90"}));

        assertThat(codes(preview.issues())).contains("E_STUDENT_NOT_ENROLLED");
    }

    @Test
    @DisplayName("文件内学号重复")
    void rejectsDuplicatedStudentNo() {
        Preview preview = preview(file(header(),
                new String[]{NO_1, "学生一", "80", "90"},
                new String[]{NO_1, "学生一", "85", "95"}));

        assertThat(codes(preview.issues())).contains("E_STUDENT_NO_DUPLICATED");
        assertThat(preview.validRows()).isEqualTo(1);
        assertThat(preview.invalidRows()).isEqualTo(1);
    }

    @Test
    @DisplayName("姓名与系统不一致")
    void rejectsNameMismatch() {
        Preview preview = preview(file(header(), new String[]{NO_1, "错误姓名", "80", "90"}));

        assertThat(codes(preview.issues())).contains("E_NAME_MISMATCH");
    }

    @Test
    @DisplayName("成绩超过满分 / 小于零 / 非数值 / 为空")
    void rejectsIllegalScores() {
        assertThat(codes(preview(file(header(), new String[]{NO_1, "学生一", "101", "90"})).issues()))
                .contains("E_SCORE_EXCEEDS_MAX");
        assertThat(codes(preview(file(header(), new String[]{NO_1, "学生一", "-1", "90"})).issues()))
                .contains("E_SCORE_NEGATIVE");
        assertThat(codes(preview(file(header(), new String[]{NO_1, "学生一", "abc", "90"})).issues()))
                .contains("E_SCORE_INVALID");
        assertThat(codes(preview(file(header(), new String[]{NO_1, "学生一", "", "90"})).issues()))
                .contains("E_SCORE_EMPTY");
    }

    @Test
    @DisplayName("错误定位到行号与字段")
    void reportsRowAndField() {
        Preview preview = preview(file(header(), new String[]{NO_1, "学生一", "85", "999"}));

        RowIssue issue = preview.issues().get(0);
        assertThat(issue.row()).isEqualTo(2);
        assertThat(issue.field()).isEqualTo(HEADER_FINAL);
        assertThat(issue.rawValue()).isEqualTo("999");
        assertThat(issue.code()).isEqualTo("E_SCORE_EXCEEDS_MAX");
    }

    @Test
    @DisplayName("已有未发布成绩时给出覆盖提醒，但不阻断")
    void warnsWhenDraftScoresExist() {
        scoreEntryService.saveStudentScores(TC, S1,
                new ScoreEntryRequest(List.of(new ScoreValue(midItem.id(), new BigDecimal("60")))),
                ACTOR);

        Preview preview = preview(validFile());

        assertThat(preview.canConfirm()).isTrue();
        assertThat(preview.overwriteStudents()).isEqualTo(1);
        assertThat(codes(preview.warnings())).contains("W_OVERWRITE");
    }

    @Test
    @DisplayName("预检不写入任何正式成绩")
    void previewDoesNotWriteScores() {
        preview(validFile());

        assertThat(countRecords()).isZero();
        assertThat(scoreRecordMapper.selectStudentsWithDraftScores(TC, List.of(S1, S2))).isEmpty();
    }

    @Test
    @DisplayName("批次与错误详情可在后续请求重新读取")
    void detailIsReadableAcrossRequests() {
        Preview preview = preview(file(header(), new String[]{NO_1, "学生一", "abc", "90"}));

        BatchDetail detail = batchImportService.detail(preview.batchId());

        assertThat(detail.batchId()).isEqualTo(preview.batchId());
        assertThat(detail.status()).isEqualTo(BatchStatus.PREVIEW);
        assertThat(detail.totalRows()).isEqualTo(1);
        assertThat(detail.invalidRows()).isEqualTo(1);
        assertThat(detail.fileName()).isEqualTo("scores.xlsx");
        assertThat(detail.context()).containsEntry("teachingClassId", TC);
        assertThat(codes(detail.issues())).contains("E_SCORE_INVALID");
        assertThat(detail.issues().get(0).row()).isEqualTo(2);
    }

    // ------------------------------------------------------------------ 确认导入

    @Test
    @DisplayName("确认导入成功，成绩可通过 A14 查询读到")
    void confirmsAndScoresVisible() {
        Preview preview = preview(validFile());

        Confirmation confirmation = batchImportService.confirm(preview.batchId(), ACTOR);

        assertThat(confirmation.status()).isEqualTo(BatchStatus.CONFIRMED);
        assertThat(confirmation.importedRows()).isEqualTo(2);
        assertThat(confirmation.importedRecords()).isEqualTo(4);
        assertThat(confirmation.overwriteStudents()).isZero();

        List<ScoreRosterView> roster = scoreEntryService
                .roster(TC, null, new PageQuery(1, 20)).items();
        assertThat(roster).hasSize(2);
        assertThat(roster.get(0).total()).isEqualByComparingTo("88.50");
        assertThat(roster.get(0).gradeLevel()).isEqualTo("良好");
        assertThat(roster.get(1).total()).isEqualByComparingTo("87.25");
        assertThat(countRecords()).isEqualTo(4);

        BatchDetail detail = batchImportService.detail(preview.batchId());
        assertThat(detail.status()).isEqualTo(BatchStatus.CONFIRMED);
        assertThat(detail.confirmedAt()).isNotNull();
        assertThat(detail.confirmedBy()).isEqualTo(ACTOR_ID);
    }

    @Test
    @DisplayName("覆盖已有未发布成绩")
    void overwritesDraftScores() {
        scoreEntryService.saveStudentScores(TC, S1,
                new ScoreEntryRequest(List.of(new ScoreValue(midItem.id(), new BigDecimal("10")))),
                ACTOR);
        Preview preview = preview(validFile());

        Confirmation confirmation = batchImportService.confirm(preview.batchId(), ACTOR);

        assertThat(confirmation.overwriteStudents()).isEqualTo(1);
        List<ScoreRosterView> roster = scoreEntryService
                .roster(TC, null, new PageQuery(1, 20)).items();
        assertThat(roster.get(0).items().get(0).score()).isEqualByComparingTo("85");
        assertThat(roster.get(0).total()).isEqualByComparingTo("88.50");
        assertThat(countRecords()).isEqualTo(4);
    }

    @Test
    @DisplayName("已确认批次不能重复确认")
    void rejectsSecondConfirmation() {
        Preview preview = preview(validFile());
        batchImportService.confirm(preview.batchId(), ACTOR);

        assertCode(() -> batchImportService.confirm(preview.batchId(), ACTOR),
                ErrorCode.BIZ_CONFLICT_STATE);
        assertThat(countRecords()).isEqualTo(4);
    }

    @Test
    @DisplayName("存在错误的批次禁止确认")
    void rejectsConfirmWhenErrors() {
        Preview preview = preview(file(header(), new String[]{NO_1, "学生一", "abc", "90"}));

        assertCode(() -> batchImportService.confirm(preview.batchId(), ACTOR),
                ErrorCode.BIZ_CONFLICT_STATE);
        assertThat(countRecords()).isZero();
        assertThat(batchImportService.detail(preview.batchId()).status()).isEqualTo(BatchStatus.PREVIEW);
    }

    @Test
    @DisplayName("批次不存在返回 404")
    void rejectsMissingBatch() {
        assertCode(() -> batchImportService.confirm("no-such-batch", ACTOR), ErrorCode.BIZ_NOT_FOUND);
        assertCode(() -> batchImportService.detail("no-such-batch"), ErrorCode.BIZ_NOT_FOUND);
    }

    @Test
    @DisplayName("预检后学生名单变化：确认失败且不写入任何成绩")
    void failsWhenRosterChangedAfterPreview() {
        Preview preview = preview(validFile());
        enrollmentMapper.deleteByStudent(TC, S2);

        assertCode(() -> batchImportService.confirm(preview.batchId(), ACTOR),
                ErrorCode.BIZ_CONFLICT_STATE);
        assertThat(countRecords()).isZero();
        assertThat(batchImportService.detail(preview.batchId()).status()).isEqualTo(BatchStatus.PREVIEW);
    }

    @Test
    @DisplayName("预检后成绩分项变化：确认失败")
    void failsWhenItemsChangedAfterPreview() {
        Preview preview = preview(validFile());
        assertThat(scoreRecordMapper.countByItem(finalItem.id())).isZero();
        scoreItemService.delete(TC, finalItem.id(), ACTOR);

        assertCode(() -> batchImportService.confirm(preview.batchId(), ACTOR),
                ErrorCode.BIZ_CONFLICT_STATE);
        assertThat(countRecords()).isZero();
    }

    @Test
    @DisplayName("预检后成绩被发布：确认失败")
    void failsWhenPublishedAfterPreview() {
        Preview preview = preview(validFile());
        publishAll();

        assertCode(() -> batchImportService.confirm(preview.batchId(), ACTOR),
                ErrorCode.BIZ_CONFLICT_STATE);
        assertThat(batchImportService.detail(preview.batchId()).status()).isEqualTo(BatchStatus.PREVIEW);
    }

    @Test
    @DisplayName("写入中途失败：整批回滚，不残留部分成绩")
    void rollsBackWholeBatchOnWriteFailure() {
        Preview preview = preview(validFile());
        // 模拟"预检后被篡改"：第 3 行（第二个学生）满分被改成 999，写入时必然失败
        jdbc.update("UPDATE sys_import_batch_row SET normalized_json = ? WHERE batch_id = ? AND row_no = 3",
                "{\"studentNo\":\"" + NO_2 + "\",\"studentId\":\"" + S2 + "\",\"scores\":{"
                        + "\"" + midItem.id() + "\":\"80\",\"" + finalItem.id() + "\":\"999\"}}",
                preview.batchId());

        assertThatThrownBy(() -> batchImportService.confirm(preview.batchId(), ACTOR))
                .isInstanceOf(BizException.class);

        assertThat(countRecords()).isZero();
        BatchDetail detail = batchImportService.detail(preview.batchId());
        assertThat(detail.status()).isEqualTo(BatchStatus.PREVIEW);
        assertThat(detail.failureSummary()).isNotNull().contains("确认导入失败");
    }

    @Test
    @DisplayName("确认后不产生重复成绩记录")
    void doesNotDuplicateRecords() {
        Preview preview = preview(validFile());
        batchImportService.confirm(preview.batchId(), ACTOR);

        Long perKey = jdbc.queryForObject(
                "SELECT COUNT(*) FROM (SELECT release_id, student_id, score_item_id, COUNT(*) c "
                        + "FROM acad_score_record GROUP BY release_id, student_id, score_item_id "
                        + "HAVING COUNT(*) > 1) t", Long.class);
        assertThat(perKey).isZero();
        assertThat(countRecords()).isEqualTo(4);
    }

    @Test
    @DisplayName("批次记录创建人、时间与状态符合结构")
    void persistsBatchAuditFields() {
        Preview preview = preview(validFile());

        var batch = batchMapper.selectBatch(preview.batchId());

        assertThat(batch.getOperatorId()).isEqualTo(ACTOR_ID);
        assertThat(batch.getCreatedBy()).isEqualTo(ACTOR_ID);
        assertThat(batch.getCreatedAt()).isNotNull();
        assertThat(batch.getBizType()).isEqualTo(ScoreImportHandler.BIZ_TYPE);
        assertThat(batch.getSourceSha256()).hasSize(64);
        assertThat(batch.getTotalRows()).isEqualTo(2);
    }

    // ------------------------------------------------------------------ 工具

    private String[] header() {
        return new String[]{"studentNo", "studentName", HEADER_MID, HEADER_FINAL};
    }

    private byte[] validFile() {
        return file(header(),
                new String[]{NO_1, "学生一", "85", "90"},
                new String[]{NO_2, "学生二", "78.5", "91"});
    }

    private byte[] file(String[] header, String[]... rows) {
        List<List<String>> content = new ArrayList<>();
        content.add(List.of(header));
        for (String[] row : rows) {
            content.add(List.of(row));
        }
        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("scores");
            for (int r = 0; r < content.size(); r++) {
                Row excelRow = sheet.createRow(r);
                List<String> cells = content.get(r);
                for (int c = 0; c < cells.size(); c++) {
                    excelRow.createCell(c).setCellValue(cells.get(c));
                }
            }
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private Preview preview(byte[] content) {
        return batchImportService.validate(ScoreImportHandler.BIZ_TYPE, "scores.xlsx",
                Map.of(ScoreImportHandler.CONTEXT_TEACHING_CLASS, TC),
                new ByteArrayInputStream(content), ACTOR);
    }

    private List<String> codes(List<RowIssue> issues) {
        return issues.stream().map(RowIssue::code).toList();
    }

    private long countRecords() {
        Long count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM acad_score_record WHERE release_id IN "
                        + "(SELECT id FROM acad_score_release WHERE teaching_class_id = ?)",
                Long.class, TC);
        return count == null ? 0 : count;
    }

    private ScoreItemView addItem(String code, String weight) {
        return scoreItemService.create(TC, new ScoreItemRequest(code, code + " 分项",
                new BigDecimal(weight), new BigDecimal("100"), null), ACTOR);
    }

    private void publishAll() {
        scoreEntryService.saveStudentScores(TC, S1, new ScoreEntryRequest(List.of(
                new ScoreValue(midItem.id(), new BigDecimal("80")),
                new ScoreValue(finalItem.id(), new BigDecimal("90")))), ACTOR);
        scoreEntryService.saveStudentScores(TC, S2, new ScoreEntryRequest(List.of(
                new ScoreValue(midItem.id(), new BigDecimal("80")),
                new ScoreValue(finalItem.id(), new BigDecimal("90")))), ACTOR);
        scoreReleaseService.publish(TC, ACTOR);
    }

    private void insertAccount(String id, String accountNo, String displayName) {
        jdbc.update("INSERT INTO sys_account (id, account_no, display_name, enabled) VALUES (?,?,?,TRUE)",
                id, accountNo, displayName);
    }

    private void assertCode(Runnable action, ErrorCode expected) {        assertThatThrownBy(action::run)
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).code())
                .isEqualTo(expected);
    }
}
