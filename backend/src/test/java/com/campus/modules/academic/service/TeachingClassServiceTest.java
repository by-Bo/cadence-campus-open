package com.campus.modules.academic.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.academic.dto.TeachingClassCreateRequest;
import com.campus.modules.academic.dto.TeachingClassUpdateRequest;
import com.campus.modules.academic.dto.TeachingClassView;
import com.campus.modules.academic.mapper.EnrollmentMapper;
import com.campus.modules.academic.mapper.TeachingClassMapper;
import com.campus.modules.academic.model.Course;
import com.campus.modules.academic.model.Semester;
import com.campus.modules.academic.model.TeachingClass;
import com.campus.modules.academic.model.TeachingClassSummary;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * A12 教学班的业务校验（Mapper 与学期/课程读取用替身）。
 */
@ExtendWith(MockitoExtension.class)
class TeachingClassServiceTest {

    private static final String SEMESTER_ID = "sem-1";
    private static final String COURSE_ID = "crs-1";
    private static final String CLASS_ID = "tc-1";
    private static final String TEACHER_ID = "teacher-01";
    private static final Actor ACTOR = new Actor("academic-01", "academic", "s-1", List.of(), Set.of());

    @Mock
    private TeachingClassMapper teachingClassMapper;

    @Mock
    private EnrollmentMapper enrollmentMapper;

    @Mock
    private SemesterService semesterService;

    @Mock
    private CourseService courseService;

    private TeachingClassService teachingClassService;
    private Semester semester;
    private Course enabledCourse;

    @BeforeEach
    void setUp() {
        teachingClassService = new TeachingClassService(teachingClassMapper, enrollmentMapper,
                semesterService, courseService);
        semester = new Semester();
        semester.setId(SEMESTER_ID);
        semester.setSemesterCode("2026-2027-1");
        semester.setStartDate(LocalDate.of(2026, 9, 7));
        semester.setEndDate(LocalDate.of(2027, 1, 10));
        semester.setEnabled(true);
        enabledCourse = course(true);
    }

    private Course course(boolean enabled) {
        Course course = new Course();
        course.setId(COURSE_ID);
        course.setCourseCode("SE301");
        course.setName("软件工程");
        course.setCredits(new BigDecimal("3.00"));
        course.setEnabled(enabled);
        return course;
    }

    private TeachingClass teachingClass(Integer capacity) {
        TeachingClass teachingClass = new TeachingClass();
        teachingClass.setId(CLASS_ID);
        teachingClass.setSemesterId(SEMESTER_ID);
        teachingClass.setCourseId(COURSE_ID);
        teachingClass.setTeacherId(TEACHER_ID);
        teachingClass.setClassCode("SE301-01");
        teachingClass.setCapacity(capacity);
        return teachingClass;
    }

    private TeachingClassSummary summary(Integer capacity, long studentCount) {
        TeachingClassSummary summary = new TeachingClassSummary();
        summary.setId(CLASS_ID);
        summary.setClassCode("SE301-01");
        summary.setSemesterId(SEMESTER_ID);
        summary.setSemesterName("2026-2027 学年第一学期");
        summary.setSemesterEnabled(true);
        summary.setCourseId(COURSE_ID);
        summary.setCourseCode("SE301");
        summary.setCourseName("软件工程");
        summary.setCourseEnabled(true);
        summary.setTeacherId(TEACHER_ID);
        summary.setTeacherName("周明");
        summary.setCapacity(capacity);
        summary.setStudentCount(studentCount);
        return summary;
    }

    private TeachingClassCreateRequest createRequest(Integer capacity) {
        return new TeachingClassCreateRequest(SEMESTER_ID, COURSE_ID, " se301-01 ", TEACHER_ID, capacity);
    }

    @Test
    @DisplayName("创建教学班成功：编码转大写，返回联表视图")
    void createsTeachingClass() {
        when(semesterService.require(SEMESTER_ID)).thenReturn(semester);
        when(courseService.require(COURSE_ID)).thenReturn(enabledCourse);
        when(teachingClassMapper.countEnabledAccount(TEACHER_ID)).thenReturn(1L);
        when(teachingClassMapper.countByCode(SEMESTER_ID, "SE301-01", null)).thenReturn(0L);
        when(teachingClassMapper.insert(any(TeachingClass.class))).thenReturn(1);
        when(teachingClassMapper.selectSummaryById(anyString())).thenReturn(summary(40, 0));

        TeachingClassView view = teachingClassService.create(createRequest(40), ACTOR);

        assertThat(view.classCode()).isEqualTo("SE301-01");
        assertThat(view.semesterName()).isEqualTo("2026-2027 学年第一学期");
        assertThat(view.courseCode()).isEqualTo("SE301");
        assertThat(view.teacherName()).isEqualTo("周明");
        assertThat(view.capacity()).isEqualTo(40);
        assertThat(view.studentCount()).isZero();
    }

    @Test
    @DisplayName("学期不存在时不能创建教学班")
    void rejectsMissingSemester() {
        when(semesterService.require(SEMESTER_ID))
                .thenThrow(new BizException(ErrorCode.BIZ_NOT_FOUND, "学期不存在"));

        assertThatThrownBy(() -> teachingClassService.create(createRequest(40), ACTOR))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).code())
                .isEqualTo(ErrorCode.BIZ_NOT_FOUND);
        verify(teachingClassMapper, never()).insert(any());
    }

    @Test
    @DisplayName("课程不存在时不能创建教学班")
    void rejectsMissingCourse() {
        when(semesterService.require(SEMESTER_ID)).thenReturn(semester);
        when(courseService.require(COURSE_ID))
                .thenThrow(new BizException(ErrorCode.BIZ_NOT_FOUND, "课程不存在"));

        assertThatThrownBy(() -> teachingClassService.create(createRequest(40), ACTOR))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).code())
                .isEqualTo(ErrorCode.BIZ_NOT_FOUND);
    }

    @Test
    @DisplayName("已停用课程不能创建新教学班")
    void rejectsDisabledCourse() {
        when(semesterService.require(SEMESTER_ID)).thenReturn(semester);
        when(courseService.require(COURSE_ID)).thenReturn(course(false));

        assertThatThrownBy(() -> teachingClassService.create(createRequest(40), ACTOR))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).code())
                .isEqualTo(ErrorCode.BIZ_CONFLICT_STATE);
        verify(teachingClassMapper, never()).insert(any());
    }

    @Test
    @DisplayName("容量必须大于 0")
    void rejectsNonPositiveCapacity() {
        when(semesterService.require(SEMESTER_ID)).thenReturn(semester);
        when(courseService.require(COURSE_ID)).thenReturn(enabledCourse);
        when(teachingClassMapper.countEnabledAccount(TEACHER_ID)).thenReturn(1L);

        assertThatThrownBy(() -> teachingClassService.create(createRequest(0), ACTOR))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).code())
                .isEqualTo(ErrorCode.PARAM_INVALID);
        verify(teachingClassMapper, never()).insert(any());
    }

    @Test
    @DisplayName("同学期教学班编码重复被拒绝")
    void rejectsDuplicateClassCode() {
        when(semesterService.require(SEMESTER_ID)).thenReturn(semester);
        when(courseService.require(COURSE_ID)).thenReturn(enabledCourse);
        when(teachingClassMapper.countEnabledAccount(TEACHER_ID)).thenReturn(1L);
        when(teachingClassMapper.countByCode(SEMESTER_ID, "SE301-01", null)).thenReturn(1L);

        assertThatThrownBy(() -> teachingClassService.create(createRequest(40), ACTOR))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).code())
                .isEqualTo(ErrorCode.BIZ_CONFLICT_STATE);
        verify(teachingClassMapper, never()).insert(any());
    }

    @Test
    @DisplayName("任课教师账号不存在或停用时被拒绝")
    void rejectsMissingTeacher() {
        when(semesterService.require(SEMESTER_ID)).thenReturn(semester);
        when(courseService.require(COURSE_ID)).thenReturn(enabledCourse);
        when(teachingClassMapper.countEnabledAccount(TEACHER_ID)).thenReturn(0L);

        assertThatThrownBy(() -> teachingClassService.create(createRequest(40), ACTOR))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).code())
                .isEqualTo(ErrorCode.BIZ_NOT_FOUND);
    }

    @Test
    @DisplayName("修改容量不能低于当前在册人数")
    void rejectsCapacityBelowEnrolled() {
        when(teachingClassMapper.selectById(CLASS_ID)).thenReturn(teachingClass(40));
        when(enrollmentMapper.countByClass(CLASS_ID)).thenReturn(5L);

        assertThatThrownBy(() -> teachingClassService.update(CLASS_ID,
                new TeachingClassUpdateRequest(null, 3), ACTOR))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).code())
                .isEqualTo(ErrorCode.PARAM_INVALID);
        verify(teachingClassMapper, never()).update(any());
    }

    @Test
    @DisplayName("修改容量与教师成功")
    void updatesCapacityAndTeacher() {
        when(teachingClassMapper.selectById(CLASS_ID)).thenReturn(teachingClass(40));
        when(enrollmentMapper.countByClass(CLASS_ID)).thenReturn(5L);
        when(teachingClassMapper.countEnabledAccount("teacher-02")).thenReturn(1L);
        when(teachingClassMapper.update(any(TeachingClass.class))).thenReturn(1);
        when(teachingClassMapper.selectSummaryById(CLASS_ID)).thenReturn(summary(20, 5));

        TeachingClassView view = teachingClassService.update(CLASS_ID,
                new TeachingClassUpdateRequest("teacher-02", 20), ACTOR);

        assertThat(view.capacity()).isEqualTo(20);
        assertThat(view.studentCount()).isEqualTo(5);
    }

    @Test
    @DisplayName("教学班不存在返回 404")
    void detailMissing() {
        when(teachingClassMapper.selectSummaryById("nope")).thenReturn(null);

        assertThatThrownBy(() -> teachingClassService.detail("nope"))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).code())
                .isEqualTo(ErrorCode.BIZ_NOT_FOUND);
    }
}
