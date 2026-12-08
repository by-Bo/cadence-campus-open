package com.campus.modules.academic.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.campus.common.util.Ids;
import com.campus.modules.academic.model.Course;
import com.campus.modules.academic.model.Semester;
import com.campus.modules.academic.model.TeachingClass;
import com.campus.modules.academic.model.TeachingClassSummary;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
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
 * A2 的 Mapper 在 H2（MODE=MySQL）上真实执行：XML 绑定、JOIN、条件筛选、分页、行锁。
 *
 * <p>根 schema.sql 尚未由组长重新汇总，因此本测试在 H2 上按模块 schema.sql 的最新定义
 * 补建 {@code acad_teaching_class.capacity} 列（仅测试库，生产用 migration_20261130_a2.sql）。</p>
 */
@SpringBootTest
@ActiveProfiles("test")
class AcademicCourseClassMapperTest {

    private static final String SEMESTER_ID = "sem-a2-test";
    private static final String COURSE_ID = "crs-a2-test";
    private static final String CLASS_ID = "tc-a2-test";
    private static final String TEACHER_ID = "t-a2-test";
    private static final String STUDENT_1 = "s-a2-test-1";
    private static final String STUDENT_2 = "s-a2-test-2";
    private static final String STUDENT_3 = "s-a2-test-3";
    private static final String OUTSIDER = "s-a2-test-9";

    @Autowired
    private SemesterMapper semesterMapper;

    @Autowired
    private CourseMapper courseMapper;

    @Autowired
    private TeachingClassMapper teachingClassMapper;

    @Autowired
    private EnrollmentMapper enrollmentMapper;

    @Autowired
    private SqlSessionFactory sqlSessionFactory;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void seed() {
        cleanup();
        insertAccount(TEACHER_ID, "TA2001", "A2 教师");
        insertAccount(STUDENT_1, "2024A201", "A2 学生一");
        insertAccount(STUDENT_2, "2024A202", "A2 学生二");
        insertAccount(STUDENT_3, "2024A203", "A2 学生三");

        Semester semester = new Semester();
        semester.setId(SEMESTER_ID);
        semester.setSemesterCode("A2-TEST-1");
        semester.setName("A2 测试学期");
        semester.setStartDate(LocalDate.of(2026, 9, 7));
        semester.setEndDate(LocalDate.of(2027, 1, 10));
        semester.setEnabled(true);
        semesterMapper.insert(semester);

        Course course = new Course();
        course.setId(COURSE_ID);
        course.setCourseCode("A2T101");
        course.setName("A2 测试课程");
        course.setCredits(new BigDecimal("3.00"));
        course.setEnabled(true);
        courseMapper.insert(course);

        TeachingClass teachingClass = new TeachingClass();
        teachingClass.setId(CLASS_ID);
        teachingClass.setSemesterId(SEMESTER_ID);
        teachingClass.setCourseId(COURSE_ID);
        teachingClass.setTeacherId(TEACHER_ID);
        teachingClass.setClassCode("A2T101-01");
        teachingClass.setCapacity(2);
        teachingClassMapper.insert(teachingClass);

        enrollmentMapper.insert(Ids.next(), CLASS_ID, STUDENT_1, "test");
        enrollmentMapper.insert(Ids.next(), CLASS_ID, STUDENT_2, "test");
    }

    @AfterEach
    void cleanup() {
        jdbc.update("DELETE FROM acad_enrollment WHERE teaching_class_id = ?", CLASS_ID);
        jdbc.update("DELETE FROM acad_teaching_class WHERE id = ?", CLASS_ID);
        jdbc.update("DELETE FROM acad_course WHERE id = ?", COURSE_ID);
        jdbc.update("DELETE FROM acad_semester WHERE id = ?", SEMESTER_ID);
        jdbc.update("DELETE FROM sys_account WHERE id IN (?,?,?,?)",
                TEACHER_ID, STUDENT_1, STUDENT_2, STUDENT_3);
    }

    private void insertAccount(String id, String accountNo, String displayName) {
        jdbc.update("INSERT INTO sys_account (id, account_no, display_name, enabled) VALUES (?,?,?,TRUE)",
                id, accountNo, displayName);
    }

    @Test
    @DisplayName("A2 的 Mapper 语句均由 XML 绑定")
    void bindsMapperStatementsFromXml() {
        var configuration = sqlSessionFactory.getConfiguration();
        assertThat(configuration.hasStatement("com.campus.modules.academic.mapper.CourseMapper.selectPage")).isTrue();
        assertThat(configuration.hasStatement("com.campus.modules.academic.mapper.CourseMapper.countTeachingClasses")).isTrue();
        assertThat(configuration.hasStatement("com.campus.modules.academic.mapper.TeachingClassMapper.selectPage")).isTrue();
        assertThat(configuration.hasStatement("com.campus.modules.academic.mapper.TeachingClassMapper.selectForUpdate")).isTrue();
        assertThat(configuration.hasStatement("com.campus.modules.academic.mapper.EnrollmentMapper.selectStudents")).isTrue();
        assertThat(configuration.hasStatement("com.campus.modules.academic.mapper.EnrollmentMapper.deleteByStudent")).isTrue();
    }

    @Test
    @DisplayName("课程列表：关键词 + 状态筛选 + 分页")
    void filtersCourses() {
        long enabledTotal = courseMapper.countPage("A2T", true);
        assertThat(enabledTotal).isEqualTo(1);

        List<Course> courses = courseMapper.selectPage("A2T", true, 0, 10);
        assertThat(courses).hasSize(1);
        assertThat(courses.get(0).getCourseCode()).isEqualTo("A2T101");
        assertThat(courses.get(0).getCredits()).isEqualByComparingTo("3.00");

        assertThat(courseMapper.selectPage("A2T", false, 0, 10)).isEmpty();
        assertThat(courseMapper.selectPage("NOPE", null, 0, 10)).isEmpty();
        assertThat(courseMapper.countByCode("A2T101", null)).isEqualTo(1);
        assertThat(courseMapper.countByCode("A2T101", COURSE_ID)).isZero();
        assertThat(courseMapper.countTeachingClasses(COURSE_ID)).isEqualTo(1);
    }

    @Test
    @DisplayName("教学班列表：JOIN 学期/课程/教师，带在册人数与容量")
    void joinsTeachingClassSummary() {
        assertThat(teachingClassMapper.countPage(SEMESTER_ID, null, null)).isEqualTo(1);

        List<TeachingClassSummary> rows = teachingClassMapper.selectPage(SEMESTER_ID, null, "A2T", 0, 10);
        assertThat(rows).hasSize(1);
        TeachingClassSummary row = rows.get(0);
        assertThat(row.getClassCode()).isEqualTo("A2T101-01");
        assertThat(row.getSemesterName()).isEqualTo("A2 测试学期");
        assertThat(row.isSemesterEnabled()).isTrue();
        assertThat(row.getCourseCode()).isEqualTo("A2T101");
        assertThat(row.getCourseName()).isEqualTo("A2 测试课程");
        assertThat(row.getTeacherId()).isEqualTo(TEACHER_ID);
        assertThat(row.getTeacherName()).isEqualTo("A2 教师");
        assertThat(row.getCapacity()).isEqualTo(2);
        assertThat(row.getStudentCount()).isEqualTo(2);

        TeachingClassSummary detail = teachingClassMapper.selectSummaryById(CLASS_ID);
        assertThat(detail).isNotNull();
        assertThat(detail.getStudentCount()).isEqualTo(2);
    }

    @Test
    @DisplayName("教学班筛选：不匹配的学期/课程/关键词返回空")
    void filtersTeachingClasses() {
        assertThat(teachingClassMapper.selectPage("sem-none", null, null, 0, 10)).isEmpty();
        assertThat(teachingClassMapper.selectPage(SEMESTER_ID, "crs-none", null, 0, 10)).isEmpty();
        assertThat(teachingClassMapper.selectPage(SEMESTER_ID, COURSE_ID, null, 0, 10)).hasSize(1);
        assertThat(teachingClassMapper.selectPage(SEMESTER_ID, null, "zzz", 0, 10)).isEmpty();
    }

    @Test
    @DisplayName("教学班行锁读取可用，并返回容量")
    void locksTeachingClassRow() {
        TeachingClass locked = teachingClassMapper.selectForUpdate(CLASS_ID);
        assertThat(locked).isNotNull();
        assertThat(locked.getCapacity()).isEqualTo(2);
        assertThat(locked.getSemesterId()).isEqualTo(SEMESTER_ID);
    }

    @Test
    @DisplayName("名单分页：总数、两页、关键词（学号/姓名）")
    void pagesEnrollments() {
        assertThat(enrollmentMapper.countStudents(CLASS_ID, null)).isEqualTo(2);

        var firstPage = enrollmentMapper.selectStudents(CLASS_ID, null, 0, 1);
        var secondPage = enrollmentMapper.selectStudents(CLASS_ID, null, 1, 1);
        assertThat(firstPage).hasSize(1);
        assertThat(secondPage).hasSize(1);
        assertThat(firstPage.get(0).getStudentId()).isNotEqualTo(secondPage.get(0).getStudentId());

        var byNo = enrollmentMapper.selectStudents(CLASS_ID, "2024A201", 0, 10);
        assertThat(byNo).hasSize(1);
        assertThat(byNo.get(0).getStudentNo()).isEqualTo("2024A201");
        assertThat(byNo.get(0).getStudentName()).isEqualTo("A2 学生一");
        assertThat(byNo.get(0).getEnrollmentId()).isNotBlank();

        var byName = enrollmentMapper.selectStudents(CLASS_ID, "学生二", 0, 10);
        assertThat(byName).hasSize(1);
    }

    @Test
    @DisplayName("批量校验用查询：启用账号集合与已入名单集合")
    void queriesAccountAndEnrollmentSets() {
        assertThat(enrollmentMapper.selectEnabledAccountIds(List.of(STUDENT_1, OUTSIDER)))
                .containsExactly(STUDENT_1);
        assertThat(enrollmentMapper.selectEnrolledStudentIds(CLASS_ID, List.of(STUDENT_1, STUDENT_3)))
                .containsExactly(STUDENT_1);
        assertThat(enrollmentMapper.countByClass(CLASS_ID)).isEqualTo(2);
        assertThat(enrollmentMapper.countByStudent(CLASS_ID, STUDENT_3)).isZero();
    }
}
