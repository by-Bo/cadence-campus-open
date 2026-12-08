package com.campus.modules.academic.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.academic.dto.CorrectionRequest;
import com.campus.modules.academic.dto.CorrectionView;
import com.campus.modules.academic.dto.MyScoreView;
import com.campus.modules.academic.dto.PublishResult;
import com.campus.modules.academic.dto.ScoreBatchRequest;
import com.campus.modules.academic.dto.ScoreBatchResult;
import com.campus.modules.academic.dto.ScoreEntryRequest;
import com.campus.modules.academic.dto.ScoreItemRequest;
import com.campus.modules.academic.dto.ScoreItemView;
import com.campus.modules.academic.dto.ScoreRosterView;
import com.campus.modules.academic.dto.ScoreValue;
import com.campus.modules.academic.dto.StudentScoreEntry;
import com.campus.modules.academic.mapper.CourseMapper;
import com.campus.modules.academic.mapper.EnrollmentMapper;
import com.campus.modules.academic.mapper.ScoreRecordMapper;
import com.campus.modules.academic.mapper.ScoreReleaseMapper;
import com.campus.modules.academic.mapper.SemesterMapper;
import com.campus.modules.academic.mapper.TeachingClassMapper;
import com.campus.modules.academic.model.Course;
import com.campus.modules.academic.model.ScoreRelease;
import com.campus.modules.academic.model.Semester;
import com.campus.modules.academic.model.TeachingClass;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.apache.ibatis.session.SqlSessionFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

/**
 * A14 成绩管理 + M11 我的成绩的真实数据库行为（H2，MODE=MySQL）。
 */
@SpringBootTest
@ActiveProfiles("test")
class ScoreManagementIntegrationTest {

    private static final Actor ACTOR = new Actor("academic-01", "academic", "s-1", List.of(), Set.of());

    private static final String SEM = "sem-a4";
    private static final String CRS = "crs-a4";
    private static final String TC = "tc-a4";
    private static final String T1 = "t-a4-1";
    private static final String S1 = "s-a4-1";
    private static final String S2 = "s-a4-2";
    private static final String S3 = "s-a4-3";
    private static final String OTHER_TC = "tc-a4-other";

    @Autowired
    private SemesterMapper semesterMapper;

    @Autowired
    private CourseMapper courseMapper;

    @Autowired
    private TeachingClassMapper teachingClassMapper;

    @Autowired
    private EnrollmentMapper enrollmentMapper;

    @Autowired
    private ScoreItemService scoreItemService;

    @Autowired
    private ScoreEntryService scoreEntryService;

    @Autowired
    private ScoreReleaseService scoreReleaseService;

    @Autowired
    private ScoreReleaseMapper releaseMapper;

    @Autowired
    private ScoreRecordMapper recordMapper;

    @Autowired
    private SqlSessionFactory sqlSessionFactory;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void seed() {
        cleanup();
        insertAccount(T1, "TA4001", "A4 教师");
        insertAccount(S1, "2024A401", "A4 学生一");
        insertAccount(S2, "2024A402", "A4 学生二");
        insertAccount(S3, "2024A403", "A4 学生三");

        Semester semester = new Semester();
        semester.setId(SEM);
        semester.setSemesterCode("A4-TEST-1");
        semester.setName("A4 测试学期");
        semester.setStartDate(LocalDate.of(2026, 9, 7));
        semester.setEndDate(LocalDate.of(2027, 1, 10));
        semester.setEnabled(true);
        semesterMapper.insert(semester);

        Course course = new Course();
        course.setId(CRS);
        course.setCourseCode("A4C101");
        course.setName("A4 测试课程");
        course.setCredits(new BigDecimal("3.00"));
        course.setEnabled(true);
        courseMapper.insert(course);

        teachingClassMapper.insert(teachingClass(TC, "A4C101-01"));
        teachingClassMapper.insert(teachingClass(OTHER_TC, "A4C101-02"));
        enrollmentMapper.insert("enr-a4-1", TC, S1, "test");
        enrollmentMapper.insert("enr-a4-2", TC, S2, "test");
    }

    @AfterEach
    void tearDown() {
        cleanup();
    }

    private void cleanup() {
        jdbc.update("DELETE FROM acad_score_correction WHERE score_record_id IN "
                + "(SELECT id FROM acad_score_record WHERE release_id IN "
                + "(SELECT id FROM acad_score_release WHERE teaching_class_id IN (?,?)))", TC, OTHER_TC);
        jdbc.update("DELETE FROM acad_score_record WHERE release_id IN "
                + "(SELECT id FROM acad_score_release WHERE teaching_class_id IN (?,?))", TC, OTHER_TC);
        jdbc.update("DELETE FROM acad_score_release WHERE teaching_class_id IN (?,?)", TC, OTHER_TC);
        jdbc.update("DELETE FROM acad_score_item WHERE teaching_class_id IN (?,?)", TC, OTHER_TC);
        jdbc.update("DELETE FROM acad_enrollment WHERE teaching_class_id IN (?,?)", TC, OTHER_TC);
        jdbc.update("DELETE FROM acad_teaching_class WHERE id IN (?,?)", TC, OTHER_TC);
        jdbc.update("DELETE FROM acad_course WHERE id = ?", CRS);
        jdbc.update("DELETE FROM acad_semester WHERE id = ?", SEM);
        jdbc.update("DELETE FROM sys_account WHERE id IN (?,?,?,?)", T1, S1, S2, S3);
    }

    // ------------------------------------------------------------------ 分项

    @Test
    @DisplayName("新增分项成功，权重/满分/排序正确")
    void addsScoreItem() {
        ScoreItemView item = addItem("平时成绩", "30", "100");

        assertThat(item.itemName()).isEqualTo("平时成绩");
        assertThat(item.weight()).isEqualByComparingTo("30");
        assertThat(item.maxScore()).isEqualByComparingTo("100");
        assertThat(item.sortOrder()).isEqualTo(1);
        assertThat(item.itemCode()).isEqualTo("ITEM-1");
        assertThat(scoreItemService.list(TC)).hasSize(1);
    }

    @Test
    @DisplayName("同一教学班重复分项名被拒绝")
    void rejectsDuplicateItemName() {
        addItem("平时成绩", "30", "100");

        assertCode(() -> addItem("平时成绩", "70", "100"), ErrorCode.BIZ_CONFLICT_STATE);
    }

    @Test
    @DisplayName("非法权重被拒绝（0 与 101）")
    void rejectsInvalidWeight() {
        assertCode(() -> addItem("A", "0", "100"), ErrorCode.PARAM_INVALID);
        assertCode(() -> addItem("B", "101", "100"), ErrorCode.PARAM_INVALID);
    }

    @Test
    @DisplayName("非法满分被拒绝（0 与 120）")
    void rejectsInvalidMaxScore() {
        assertCode(() -> addItem("A", "50", "0"), ErrorCode.PARAM_INVALID);
        assertCode(() -> addItem("B", "50", "120"), ErrorCode.PARAM_INVALID);
    }

    @Test
    @DisplayName("分项编码可显式指定，重复编码被拒绝")
    void rejectsDuplicateItemCode() {
        scoreItemService.create(TC, new ScoreItemRequest("MID", "期中", new BigDecimal("40"),
                new BigDecimal("100"), 1), ACTOR);

        assertCode(() -> scoreItemService.create(TC, new ScoreItemRequest("mid", "期末",
                new BigDecimal("60"), new BigDecimal("100"), 2), ACTOR), ErrorCode.BIZ_CONFLICT_STATE);
    }

    @Test
    @DisplayName("分项权重合计不为 100 时发布失败")
    void rejectsPublishWhenWeightSumIsNotHundred() {
        ScoreItemView a = addItem("A", "30", "100");
        addItem("B", "60", "100");
        enter(S1, value(a, "80"));

        assertCode(() -> scoreReleaseService.publish(TC, ACTOR), ErrorCode.BIZ_CONFLICT_STATE);
    }

    @Test
    @DisplayName("已有成绩记录的分项不允许删除")
    void rejectsItemDeleteWhenRecordsExist() {
        ScoreItemView a = addItem("A", "100", "100");
        enter(S1, value(a, "80"));

        assertCode(() -> scoreItemService.delete(TC, a.id(), ACTOR), ErrorCode.BIZ_CONFLICT_STATE);
    }

    @Test
    @DisplayName("无成绩记录的分项可以删除")
    void deletesUnusedItem() {
        ScoreItemView a = addItem("A", "100", "100");

        scoreItemService.delete(TC, a.id(), ACTOR);

        assertThat(scoreItemService.list(TC)).isEmpty();
    }

    @Test
    @DisplayName("修改分项：降低满分到低于已有成绩时被拒绝")
    void rejectsMaxScoreBelowExistingRecords() {
        ScoreItemView a = addItem("A", "100", "100");
        enter(S1, value(a, "80"));

        assertCode(() -> scoreItemService.update(TC, a.id(),
                new ScoreItemRequest(null, "A", new BigDecimal("100"), new BigDecimal("60"), 1), ACTOR),
                ErrorCode.PARAM_INVALID);
    }

    @Test
    @DisplayName("成绩发布后不允许再改分项定义")
    void rejectsItemUpdateAfterPublish() {
        List<ScoreItemView> items = addStandardItems();
        enterAllStudents(items, "80", "90");
        scoreReleaseService.publish(TC, ACTOR);

        assertCode(() -> scoreItemService.update(TC, items.get(0).id(),
                new ScoreItemRequest(null, "平时成绩", new BigDecimal("40"), new BigDecimal("100"), 1), ACTOR),
                ErrorCode.BIZ_CONFLICT_STATE);
    }

    // ------------------------------------------------------------------ 录入

    @Test
    @DisplayName("录入成绩成功：名单显示分项、总分与等级")
    void entersScoresAndComputesTotal() {
        List<ScoreItemView> items = addStandardItems();
        enter(S1, value(items.get(0), "85"), value(items.get(1), "90"));

        PageResult<ScoreRosterView> page = scoreEntryService.roster(TC, null, new PageQuery(1, 20));
        ScoreRosterView s1 = row(page, S1);

        assertThat(s1.studentNo()).isEqualTo("2024A401");
        assertThat(s1.items()).hasSize(2);
        assertThat(s1.items().get(0).score()).isEqualByComparingTo("85");
        assertThat(s1.total()).isEqualByComparingTo("88.50");
        assertThat(s1.gradeLevel()).isEqualTo("良好");
        assertThat(s1.status()).isEqualTo("DRAFT");
        assertThat(row(page, S2).status()).isEqualTo("EMPTY");
        assertThat(row(page, S2).total()).isNull();
    }

    @Test
    @DisplayName("学生不在教学班名单时拒绝录入")
    void rejectsStudentNotEnrolled() {
        ScoreItemView a = addItem("A", "100", "100");

        assertCode(() -> enter(S3, value(a, "80")), ErrorCode.PARAM_INVALID);
    }

    @Test
    @DisplayName("分项不属于该教学班时拒绝录入")
    void rejectsItemOfAnotherClass() {
        addItem("本班分项", "100", "100");
        ScoreItemView other = scoreItemService.create(OTHER_TC,
                new ScoreItemRequest(null, "别的班分项", new BigDecimal("100"), new BigDecimal("100"), 1),
                ACTOR);

        assertCode(() -> enter(S1, value(other, "80")), ErrorCode.PARAM_INVALID);
    }

    @Test
    @DisplayName("成绩小于 0 被拒绝")
    void rejectsNegativeScore() {
        ScoreItemView a = addItem("A", "100", "100");

        assertCode(() -> enter(S1, value(a, "-1")), ErrorCode.PARAM_INVALID);
    }

    @Test
    @DisplayName("成绩超过分项满分被拒绝")
    void rejectsScoreAboveMaxScore() {
        ScoreItemView a = addItem("A", "100", "50");

        assertCode(() -> enter(S1, value(a, "51")), ErrorCode.PARAM_INVALID);
    }

    @Test
    @DisplayName("草稿成绩可以反复修改")
    void updatesDraftScore() {
        ScoreItemView a = addItem("A", "100", "100");
        enter(S1, value(a, "70"));
        enter(S1, value(a, "90"));

        PageResult<ScoreRosterView> page = scoreEntryService.roster(TC, null, new PageQuery(1, 20));
        assertThat(row(page, S1).total()).isEqualByComparingTo("90.00");
        assertThat(countRecords()).isEqualTo(1);
    }

    @Test
    @DisplayName("成绩发布后普通录入接口关闭")
    void rejectsEntryAfterPublish() {
        List<ScoreItemView> items = addStandardItems();
        enterAllStudents(items, "80", "90");
        scoreReleaseService.publish(TC, ACTOR);

        assertCode(() -> enter(S1, value(items.get(0), "60")), ErrorCode.BIZ_CONFLICT_STATE);
    }

    @Test
    @DisplayName("批量录入成功")
    void savesBatch() {
        List<ScoreItemView> items = addStandardItems();
        ScoreBatchResult result = scoreEntryService.saveBatch(TC, new ScoreBatchRequest(List.of(
                new StudentScoreEntry(S1, List.of(value(items.get(0), "80"), value(items.get(1), "90"))),
                new StudentScoreEntry(S2, List.of(value(items.get(0), "70"), value(items.get(1), "60"))))),
                ACTOR);

        assertThat(result.savedStudents()).isEqualTo(2);
        assertThat(result.savedScores()).isEqualTo(4);
        PageResult<ScoreRosterView> page = scoreEntryService.roster(TC, null, new PageQuery(1, 20));
        assertThat(row(page, S1).total()).isEqualByComparingTo("87.00");
        assertThat(row(page, S2).total()).isEqualByComparingTo("63.00");
    }

    @Test
    @DisplayName("批量录入含未在册学生时整批不写入")
    void rollsBackBatchWhenStudentMissing() {
        List<ScoreItemView> items = addStandardItems();

        assertCode(() -> scoreEntryService.saveBatch(TC, new ScoreBatchRequest(List.of(
                new StudentScoreEntry(S1, List.of(value(items.get(0), "80"))),
                new StudentScoreEntry(S3, List.of(value(items.get(0), "70"))))), ACTOR),
                ErrorCode.PARAM_INVALID);
        assertThat(countRecords()).isZero();
        assertThat(releaseMapper.selectLatest(TC)).isNull();
    }

    @Test
    @DisplayName("批量请求内重复学生被拒绝")
    void rejectsDuplicateStudentInBatch() {
        List<ScoreItemView> items = addStandardItems();

        assertCode(() -> scoreEntryService.saveBatch(TC, new ScoreBatchRequest(List.of(
                new StudentScoreEntry(S1, List.of(value(items.get(0), "80"))),
                new StudentScoreEntry(S1, List.of(value(items.get(1), "90"))))), ACTOR),
                ErrorCode.PARAM_INVALID);
    }

    @Test
    @DisplayName("批量录入超过 200 人被拒绝")
    void rejectsTooManyStudentsInBatch() {
        List<ScoreItemView> items = addStandardItems();
        List<StudentScoreEntry> entries = new ArrayList<>();
        for (int i = 0; i < 201; i++) {
            entries.add(new StudentScoreEntry("s-" + i, List.of(value(items.get(0), "80"))));
        }

        assertCode(() -> scoreEntryService.saveBatch(TC, new ScoreBatchRequest(entries), ACTOR),
                ErrorCode.PARAM_INVALID);
    }

    @Test
    @DisplayName("名单分页与关键词筛选")
    void pagesRoster() {
        List<ScoreItemView> items = addStandardItems();
        enterAllStudents(items, "80", "90");

        PageResult<ScoreRosterView> first = scoreEntryService.roster(TC, null, new PageQuery(1, 1));
        PageResult<ScoreRosterView> second = scoreEntryService.roster(TC, null, new PageQuery(2, 1));
        PageResult<ScoreRosterView> byKeyword = scoreEntryService.roster(TC, "学生二", new PageQuery(1, 20));

        assertThat(first.total()).isEqualTo(2);
        assertThat(first.items()).hasSize(1);
        assertThat(second.items()).hasSize(1);
        assertThat(byKeyword.items()).hasSize(1);
        assertThat(byKeyword.items().get(0).studentId()).isEqualTo(S2);
    }

    // ------------------------------------------------------------------ 发布

    @Test
    @DisplayName("未配置分项不能发布")
    void rejectsPublishWithoutItems() {
        assertCode(() -> scoreReleaseService.publish(TC, ACTOR), ErrorCode.BIZ_CONFLICT_STATE);
    }

    @Test
    @DisplayName("缺少学生成绩时发布失败并指出人数")
    void rejectsPublishWithMissingScores() {
        List<ScoreItemView> items = addStandardItems();
        enter(S1, value(items.get(0), "80"), value(items.get(1), "90"));

        String message = messageOf(() -> scoreReleaseService.publish(TC, ACTOR));
        assertThat(message).contains("1 名学生").contains(S2);
        assertThat(releaseMapper.selectPublished(TC)).isNull();
    }

    @Test
    @DisplayName("发布成功：版本置为 PUBLISHED 并记录发布时间")
    void publishesSuccessfully() {
        List<ScoreItemView> items = addStandardItems();
        enterAllStudents(items, "80", "90");

        PublishResult result = scoreReleaseService.publish(TC, ACTOR);

        assertThat(result.status()).isEqualTo(ScoreRelease.STATUS_PUBLISHED);
        assertThat(result.releaseVersion()).isEqualTo(1);
        assertThat(result.studentCount()).isEqualTo(2);
        assertThat(result.itemCount()).isEqualTo(2);
        assertThat(result.totalWeight()).isEqualByComparingTo("100");
        assertThat(result.publishedAt()).isNotNull();

        ScoreRelease published = releaseMapper.selectPublished(TC);
        assertThat(published).isNotNull();
        assertThat(published.getId()).isEqualTo(result.releaseId());
    }

    @Test
    @DisplayName("重复发布被拒绝")
    void rejectsSecondPublish() {
        List<ScoreItemView> items = addStandardItems();
        enterAllStudents(items, "80", "90");
        scoreReleaseService.publish(TC, ACTOR);

        assertCode(() -> scoreReleaseService.publish(TC, ACTOR), ErrorCode.BIZ_CONFLICT_STATE);
    }

    @Test
    @DisplayName("发布后名单状态为 PUBLISHED")
    void rosterShowsPublishedStatus() {
        List<ScoreItemView> items = addStandardItems();
        enterAllStudents(items, "80", "90");
        scoreReleaseService.publish(TC, ACTOR);

        PageResult<ScoreRosterView> page = scoreEntryService.roster(TC, null, new PageQuery(1, 20));

        assertThat(page.items()).allMatch(row -> "PUBLISHED".equals(row.status()));
    }

    // ------------------------------------------------------------------ 学生查询

    @Test
    @DisplayName("发布前学生查不到成绩")
    void myScoresEmptyBeforePublish() {
        List<ScoreItemView> items = addStandardItems();
        enterAllStudents(items, "80", "90");

        assertThat(scoreReleaseService.myScores(S1, SEM, null)).isEmpty();
    }

    @Test
    @DisplayName("发布后学生只看到自己的成绩")
    void myScoresOnlyOwn() {
        List<ScoreItemView> items = addStandardItems();
        enter(S1, value(items.get(0), "85"), value(items.get(1), "90"));
        enter(S2, value(items.get(0), "70"), value(items.get(1), "60"));
        scoreReleaseService.publish(TC, ACTOR);

        List<MyScoreView> s1 = scoreReleaseService.myScores(S1, SEM, null);
        List<MyScoreView> s2 = scoreReleaseService.myScores(S2, SEM, null);

        assertThat(s1).hasSize(1);
        assertThat(s1.get(0).total()).isEqualByComparingTo("88.50");
        assertThat(s1.get(0).gradeLevel()).isEqualTo("良好");
        assertThat(s1.get(0).courseName()).isEqualTo("A4 测试课程");
        assertThat(s1.get(0).teacherName()).isEqualTo("A4 教师");
        assertThat(s1.get(0).items()).hasSize(2);
        assertThat(s2.get(0).total()).isEqualByComparingTo("63.00");
        assertThat(s2.get(0).gradeLevel()).isEqualTo("及格");
    }

    @Test
    @DisplayName("学生成绩支持学期与教学班筛选；无成绩返回空集合")
    void myScoresFiltering() {
        List<ScoreItemView> items = addStandardItems();
        enterAllStudents(items, "80", "90");
        scoreReleaseService.publish(TC, ACTOR);

        assertThat(scoreReleaseService.myScores(S1, SEM, TC)).hasSize(1);
        assertThat(scoreReleaseService.myScores(S1, "no-such-semester", null)).isEmpty();
        assertThat(scoreReleaseService.myScores(S1, null, OTHER_TC)).isEmpty();
        assertThat(scoreReleaseService.myScores(S3, null, null)).isEmpty();
    }

    @Test
    @DisplayName("学生身份缺失时拒绝查询")
    void rejectsMyScoresWithoutStudentId() {
        assertCode(() -> scoreReleaseService.myScores("  ", null, null), ErrorCode.PARAM_INVALID);
    }

    // ------------------------------------------------------------------ 更正

    @Test
    @DisplayName("更正已发布成绩：记录旧值新值并重算总分")
    void correctsPublishedScore() {
        List<ScoreItemView> items = addStandardItems();
        enterAllStudents(items, "85", "90");
        scoreReleaseService.publish(TC, ACTOR);

        CorrectionView view = scoreReleaseService.correct(TC, S1,
                new CorrectionRequest(items.get(1).id(), new BigDecimal("100"), "录入笔误"), ACTOR);

        assertThat(view.oldScore()).isEqualByComparingTo("90");
        assertThat(view.newScore()).isEqualByComparingTo("100");
        assertThat(view.oldTotal()).isEqualByComparingTo("88.50");
        assertThat(view.newTotal()).isEqualByComparingTo("95.50");
        assertThat(view.gradeLevel()).isEqualTo("优秀");
        assertThat(view.reason()).isEqualTo("录入笔误");
        assertThat(view.correctionId()).isNotBlank();

        PageResult<ScoreRosterView> page = scoreEntryService.roster(TC, null, new PageQuery(1, 20));
        assertThat(row(page, S1).total()).isEqualByComparingTo("95.50");
    }

    @Test
    @DisplayName("更正必须填写原因")
    void rejectsCorrectionWithoutReason() {
        List<ScoreItemView> items = addStandardItems();
        enterAllStudents(items, "80", "90");
        scoreReleaseService.publish(TC, ACTOR);

        assertCode(() -> scoreReleaseService.correct(TC, S1,
                new CorrectionRequest(items.get(0).id(), new BigDecimal("100"), "  "), ACTOR),
                ErrorCode.PARAM_INVALID);
    }

    @Test
    @DisplayName("更正后的成绩必须合法")
    void rejectsCorrectionAboveMaxScore() {
        List<ScoreItemView> items = addStandardItems();
        enterAllStudents(items, "80", "90");
        scoreReleaseService.publish(TC, ACTOR);

        assertCode(() -> scoreReleaseService.correct(TC, S1,
                new CorrectionRequest(items.get(0).id(), new BigDecimal("-1"), "负数"), ACTOR),
                ErrorCode.PARAM_INVALID);
        assertCode(() -> scoreReleaseService.correct(TC, S1,
                new CorrectionRequest(items.get(0).id(), new BigDecimal("101"), "超满分"), ACTOR),
                ErrorCode.PARAM_INVALID);
    }

    @Test
    @DisplayName("未发布成绩不允许更正")
    void rejectsCorrectionBeforePublish() {
        List<ScoreItemView> items = addStandardItems();
        enterAllStudents(items, "80", "90");

        assertCode(() -> scoreReleaseService.correct(TC, S1,
                new CorrectionRequest(items.get(0).id(), new BigDecimal("90"), "提前改"), ACTOR),
                ErrorCode.BIZ_CONFLICT_STATE);
    }

    @Test
    @DisplayName("更正不存在的成绩记录返回 404")
    void rejectsCorrectionForMissingRecord() {
        List<ScoreItemView> items = addStandardItems();
        enterAllStudents(items, "80", "90");
        scoreReleaseService.publish(TC, ACTOR);

        assertCode(() -> scoreReleaseService.correct(TC, S3,
                new CorrectionRequest(items.get(0).id(), new BigDecimal("90"), "无记录"), ACTOR),
                ErrorCode.BIZ_NOT_FOUND);
    }

    @Test
    @DisplayName("更正历史可追溯：保留旧值与新值与原因")
    void keepsCorrectionHistory() {
        List<ScoreItemView> items = addStandardItems();
        enterAllStudents(items, "85", "90");
        scoreReleaseService.publish(TC, ACTOR);
        scoreReleaseService.correct(TC, S1,
                new CorrectionRequest(items.get(1).id(), new BigDecimal("100"), "第一次更正"), ACTOR);
        scoreReleaseService.correct(TC, S1,
                new CorrectionRequest(items.get(1).id(), new BigDecimal("95"), "第二次更正"), ACTOR);

        var history = scoreReleaseService.corrections(TC, S1);

        assertThat(history).hasSize(2);
        assertThat(history.get(0).oldScore()).isEqualByComparingTo("90");
        assertThat(history.get(0).newScore()).isEqualByComparingTo("100");
        assertThat(history.get(0).reason()).isEqualTo("第一次更正");
        assertThat(history.get(1).oldScore()).isEqualByComparingTo("100");
        assertThat(history.get(1).newScore()).isEqualByComparingTo("95");
        assertThat(history.get(1).operatorId()).isEqualTo("academic-01");

        PageResult<ScoreRosterView> page = scoreEntryService.roster(TC, null, new PageQuery(1, 20));
        assertThat(row(page, S1).total()).isEqualByComparingTo("92.00");
    }

    // ------------------------------------------------------------------ Mapper

    @Test
    @DisplayName("成绩相关 Mapper 语句均由 XML 绑定")
    void bindsScoreStatements() {
        var configuration = sqlSessionFactory.getConfiguration();
        assertThat(configuration.hasStatement(
                "com.campus.modules.academic.mapper.ScoreItemMapper.selectByClass")).isTrue();
        assertThat(configuration.hasStatement(
                "com.campus.modules.academic.mapper.ScoreReleaseMapper.markPublished")).isTrue();
        assertThat(configuration.hasStatement(
                "com.campus.modules.academic.mapper.ScoreRecordMapper.selectPublishedByStudent")).isTrue();
        assertThat(configuration.hasStatement(
                "com.campus.modules.academic.mapper.ScoreCorrectionMapper.selectByRecord")).isTrue();
        assertThat(configuration.hasStatement(
                "com.campus.modules.academic.mapper.EnrollmentMapper.selectStudentIdsOfClass")).isTrue();
    }

    @Test
    @DisplayName("发布查询只返回 PUBLISHED 版本（DRAFT 不可见）")
    void publishedQueryIgnoresDraft() {
        List<ScoreItemView> items = addStandardItems();
        enterAllStudents(items, "80", "90");

        assertThat(recordMapper.selectPublishedByStudent(S1, null, null)).isEmpty();

        scoreReleaseService.publish(TC, ACTOR);

        assertThat(recordMapper.selectPublishedByStudent(S1, null, null)).hasSize(2);
    }

    // ------------------------------------------------------------------ 工具

    private List<ScoreItemView> addStandardItems() {
        return List.of(addItem("平时成绩", "30", "100"), addItem("期末考试", "70", "100"));
    }

    private ScoreItemView addItem(String name, String weight, String maxScore) {
        return scoreItemService.create(TC, new ScoreItemRequest(null, name,
                new BigDecimal(weight), new BigDecimal(maxScore), null), ACTOR);
    }

    private ScoreValue value(ScoreItemView item, String score) {
        return new ScoreValue(item.id(), new BigDecimal(score));
    }

    private ScoreBatchResult enter(String studentId, ScoreValue... values) {
        return scoreEntryService.saveStudentScores(TC, studentId,
                new ScoreEntryRequest(List.of(values)), ACTOR);
    }

    private void enterAllStudents(List<ScoreItemView> items, String first, String second) {
        enter(S1, value(items.get(0), first), value(items.get(1), second));
        enter(S2, value(items.get(0), first), value(items.get(1), second));
    }

    private ScoreRosterView row(PageResult<ScoreRosterView> page, String studentId) {
        return page.items().stream()
                .filter(item -> studentId.equals(item.studentId()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("名单中缺少学生：" + studentId));
    }

    private long countRecords() {
        Long count = jdbc.queryForObject("SELECT COUNT(*) FROM acad_score_record", Long.class);
        return count == null ? 0 : count;
    }

    private void assertCode(Runnable action, ErrorCode expected) {
        assertThatThrownBy(action::run)
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).code())
                .isEqualTo(expected);
    }

    private String messageOf(Runnable action) {
        try {
            action.run();
        } catch (BizException e) {
            return e.getMessage();
        }
        throw new AssertionError("预期抛出 BizException，但调用成功");
    }

    private void insertAccount(String id, String accountNo, String displayName) {
        jdbc.update("INSERT INTO sys_account (id, account_no, display_name, enabled) VALUES (?,?,?,TRUE)",
                id, accountNo, displayName);
    }

    private TeachingClass teachingClass(String id, String classCode) {
        TeachingClass teachingClass = new TeachingClass();
        teachingClass.setId(id);
        teachingClass.setSemesterId(SEM);
        teachingClass.setCourseId(CRS);
        teachingClass.setTeacherId(T1);
        teachingClass.setClassCode(classCode);
        teachingClass.setCapacity(40);
        return teachingClass;
    }
}
