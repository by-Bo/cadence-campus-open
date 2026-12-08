package com.campus.modules.academic.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.academic.dto.EnrollmentAddRequest;
import com.campus.modules.academic.dto.EnrollmentBatchRequest;
import com.campus.modules.academic.dto.EnrollmentBatchResult;
import com.campus.modules.academic.dto.EnrollmentStudentView;
import com.campus.modules.academic.mapper.EnrollmentMapper;
import com.campus.modules.academic.model.EnrollmentStudent;
import com.campus.modules.academic.model.Semester;
import com.campus.modules.academic.model.TeachingClass;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 教学班学生名单的业务校验与事务/容量控制（Mapper 用替身）。
 */
@ExtendWith(MockitoExtension.class)
class EnrollmentServiceTest {

    private static final String CLASS_ID = "tc-1";
    private static final String SEMESTER_ID = "sem-1";
    private static final Actor ACTOR = new Actor("academic-01", "academic", "s-1", List.of(), Set.of());

    @Mock
    private EnrollmentMapper enrollmentMapper;

    @Mock
    private TeachingClassService teachingClassService;

    @Mock
    private SemesterService semesterService;

    private EnrollmentService enrollmentService;

    @BeforeEach
    void setUp() {
        enrollmentService = new EnrollmentService(enrollmentMapper, teachingClassService, semesterService);
    }

    private TeachingClass teachingClass(Integer capacity) {
        TeachingClass teachingClass = new TeachingClass();
        teachingClass.setId(CLASS_ID);
        teachingClass.setSemesterId(SEMESTER_ID);
        teachingClass.setCapacity(capacity);
        teachingClass.setClassCode("SE301-01");
        return teachingClass;
    }

    private Semester semester(boolean enabled) {
        Semester semester = new Semester();
        semester.setId(SEMESTER_ID);
        semester.setSemesterCode("2026-2027-1");
        semester.setStartDate(LocalDate.of(2026, 9, 7));
        semester.setEndDate(LocalDate.of(2027, 1, 10));
        semester.setEnabled(enabled);
        return semester;
    }

    private void stubActiveSemester() {
        when(semesterService.require(SEMESTER_ID)).thenReturn(semester(true));
    }

    @Test
    @DisplayName("添加学生成功并返回当前人数")
    void addsStudent() {
        when(teachingClassService.lock(CLASS_ID)).thenReturn(teachingClass(10));
        stubActiveSemester();
        when(enrollmentMapper.selectEnabledAccountIds(List.of("s-1"))).thenReturn(List.of("s-1"));
        when(enrollmentMapper.countByStudent(CLASS_ID, "s-1")).thenReturn(0L);
        when(enrollmentMapper.countByClass(CLASS_ID)).thenReturn(0L, 1L);
        when(enrollmentMapper.insert(anyString(), eq(CLASS_ID), eq("s-1"), any())).thenReturn(1);

        EnrollmentBatchResult result = enrollmentService.addStudent(CLASS_ID,
                new EnrollmentAddRequest("s-1"), ACTOR);

        assertThat(result.added()).isEqualTo(1);
        assertThat(result.totalStudents()).isEqualTo(1);
    }

    @Test
    @DisplayName("重复添加学生被拒绝")
    void rejectsDuplicateStudent() {
        when(teachingClassService.lock(CLASS_ID)).thenReturn(teachingClass(10));
        stubActiveSemester();
        when(enrollmentMapper.selectEnabledAccountIds(List.of("s-1"))).thenReturn(List.of("s-1"));
        when(enrollmentMapper.countByStudent(CLASS_ID, "s-1")).thenReturn(1L);

        assertThatThrownBy(() -> enrollmentService.addStudent(CLASS_ID,
                new EnrollmentAddRequest("s-1"), ACTOR))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).code())
                .isEqualTo(ErrorCode.BIZ_CONFLICT_STATE);
        verify(enrollmentMapper, never()).insert(any(), any(), any(), any());
    }

    @Test
    @DisplayName("超出容量添加被拒绝")
    void rejectsOverCapacity() {
        when(teachingClassService.lock(CLASS_ID)).thenReturn(teachingClass(2));
        stubActiveSemester();
        when(enrollmentMapper.selectEnabledAccountIds(List.of("s-3"))).thenReturn(List.of("s-3"));
        when(enrollmentMapper.countByStudent(CLASS_ID, "s-3")).thenReturn(0L);
        when(enrollmentMapper.countByClass(CLASS_ID)).thenReturn(2L);

        assertThatThrownBy(() -> enrollmentService.addStudent(CLASS_ID,
                new EnrollmentAddRequest("s-3"), ACTOR))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).code())
                .isEqualTo(ErrorCode.BIZ_CONFLICT_STATE);
        verify(enrollmentMapper, never()).insert(any(), any(), any(), any());
    }

    @Test
    @DisplayName("学生账号不存在或停用时被拒绝")
    void rejectsUnknownStudent() {
        when(teachingClassService.lock(CLASS_ID)).thenReturn(teachingClass(10));
        stubActiveSemester();
        when(enrollmentMapper.selectEnabledAccountIds(List.of("ghost"))).thenReturn(List.of());

        assertThatThrownBy(() -> enrollmentService.addStudent(CLASS_ID,
                new EnrollmentAddRequest("ghost"), ACTOR))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).code())
                .isEqualTo(ErrorCode.PARAM_INVALID);
    }

    @Test
    @DisplayName("学期已停用时不允许调整名单")
    void rejectsDisabledSemester() {
        when(teachingClassService.lock(CLASS_ID)).thenReturn(teachingClass(10));
        when(semesterService.require(SEMESTER_ID)).thenReturn(semester(false));

        assertThatThrownBy(() -> enrollmentService.addStudent(CLASS_ID,
                new EnrollmentAddRequest("s-1"), ACTOR))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).code())
                .isEqualTo(ErrorCode.BIZ_CONFLICT_STATE);
    }

    @Test
    @DisplayName("批量添加成功，返回数量与总人数")
    void addsStudentsInBatch() {
        List<String> ids = List.of("s-1", "s-2", "s-3");
        when(teachingClassService.lock(CLASS_ID)).thenReturn(teachingClass(10));
        stubActiveSemester();
        when(enrollmentMapper.selectEnabledAccountIds(ids)).thenReturn(ids);
        when(enrollmentMapper.selectEnrolledStudentIds(CLASS_ID, ids)).thenReturn(List.of());
        when(enrollmentMapper.countByClass(CLASS_ID)).thenReturn(0L, 3L);
        when(enrollmentMapper.insert(anyString(), eq(CLASS_ID), anyString(), any())).thenReturn(1);

        EnrollmentBatchResult result = enrollmentService.addStudents(CLASS_ID,
                new EnrollmentBatchRequest(ids), ACTOR);

        assertThat(result.added()).isEqualTo(3);
        assertThat(result.totalStudents()).isEqualTo(3);
        verify(enrollmentMapper, times(3)).insert(anyString(), eq(CLASS_ID), anyString(), any());
    }

    @Test
    @DisplayName("批量请求内重复 studentId 被拒绝")
    void rejectsDuplicatedIdsInRequest() {
        assertThatThrownBy(() -> enrollmentService.addStudents(CLASS_ID,
                new EnrollmentBatchRequest(List.of("s-1", "s-1")), ACTOR))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).code())
                .isEqualTo(ErrorCode.PARAM_INVALID);
        verify(enrollmentMapper, never()).insert(any(), any(), any(), any());
    }

    @Test
    @DisplayName("批量中任一学生不存在则整批不写入（原子性）")
    void rollsBackWholeBatchWhenAnyStudentMissing() {
        List<String> ids = List.of("s-1", "ghost");
        when(teachingClassService.lock(CLASS_ID)).thenReturn(teachingClass(10));
        stubActiveSemester();
        when(enrollmentMapper.selectEnabledAccountIds(ids)).thenReturn(List.of("s-1"));

        assertThatThrownBy(() -> enrollmentService.addStudents(CLASS_ID,
                new EnrollmentBatchRequest(ids), ACTOR))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).code())
                .isEqualTo(ErrorCode.PARAM_INVALID);
        verify(enrollmentMapper, never()).insert(any(), any(), any(), any());
    }

    @Test
    @DisplayName("批量添加超容量被拒绝")
    void rejectsBatchOverCapacity() {
        List<String> ids = List.of("s-1", "s-2", "s-3");
        when(teachingClassService.lock(CLASS_ID)).thenReturn(teachingClass(4));
        stubActiveSemester();
        when(enrollmentMapper.selectEnabledAccountIds(ids)).thenReturn(ids);
        when(enrollmentMapper.selectEnrolledStudentIds(CLASS_ID, ids)).thenReturn(List.of());
        when(enrollmentMapper.countByClass(CLASS_ID)).thenReturn(2L);

        assertThatThrownBy(() -> enrollmentService.addStudents(CLASS_ID,
                new EnrollmentBatchRequest(ids), ACTOR))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).code())
                .isEqualTo(ErrorCode.BIZ_CONFLICT_STATE);
        verify(enrollmentMapper, never()).insert(any(), any(), any(), any());
    }

    @Test
    @DisplayName("批量中已有学生在名单内时拒绝")
    void rejectsBatchWithAlreadyEnrolled() {
        List<String> ids = List.of("s-1", "s-2");
        when(teachingClassService.lock(CLASS_ID)).thenReturn(teachingClass(10));
        stubActiveSemester();
        when(enrollmentMapper.selectEnabledAccountIds(ids)).thenReturn(ids);
        when(enrollmentMapper.selectEnrolledStudentIds(CLASS_ID, ids)).thenReturn(List.of("s-2"));

        assertThatThrownBy(() -> enrollmentService.addStudents(CLASS_ID,
                new EnrollmentBatchRequest(ids), ACTOR))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).code())
                .isEqualTo(ErrorCode.BIZ_CONFLICT_STATE);
    }

    @Test
    @DisplayName("一次超过 200 人被拒绝")
    void rejectsTooManyStudents() {
        List<String> ids = IntStream.rangeClosed(1, 201).mapToObj(i -> "s-" + i).toList();

        assertThatThrownBy(() -> enrollmentService.addStudents(CLASS_ID,
                new EnrollmentBatchRequest(ids), ACTOR))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).code())
                .isEqualTo(ErrorCode.PARAM_INVALID);
        verify(enrollmentMapper, never()).insert(any(), any(), any(), any());
    }

    @Test
    @DisplayName("空名单被拒绝")
    void rejectsEmptyBatch() {
        assertThatThrownBy(() -> enrollmentService.addStudents(CLASS_ID,
                new EnrollmentBatchRequest(new ArrayList<>()), ACTOR))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).code())
                .isEqualTo(ErrorCode.PARAM_INVALID);
    }

    @Test
    @DisplayName("移出学生只删除名单关系，不触碰其它数据")
    void removesStudentOnlyEnrollment() {
        when(teachingClassService.lock(CLASS_ID)).thenReturn(teachingClass(10));
        when(enrollmentMapper.countByStudent(CLASS_ID, "s-1")).thenReturn(1L);
        when(enrollmentMapper.deleteByStudent(CLASS_ID, "s-1")).thenReturn(1);

        enrollmentService.removeStudent(CLASS_ID, "s-1", ACTOR);

        verify(enrollmentMapper).deleteByStudent(CLASS_ID, "s-1");
        verify(enrollmentMapper, never()).insert(any(), any(), any(), any());
        verify(enrollmentMapper, never()).deleteByStudent(CLASS_ID, "s-2");
    }

    @Test
    @DisplayName("移出不在名单中的学生返回 404")
    void removesMissingStudent() {
        when(teachingClassService.lock(CLASS_ID)).thenReturn(teachingClass(10));
        when(enrollmentMapper.countByStudent(CLASS_ID, "ghost")).thenReturn(0L);

        assertThatThrownBy(() -> enrollmentService.removeStudent(CLASS_ID, "ghost", ACTOR))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).code())
                .isEqualTo(ErrorCode.BIZ_NOT_FOUND);
        verify(enrollmentMapper, never()).deleteByStudent(anyString(), anyString());
    }

    @Test
    @DisplayName("名单查询支持关键词与分页结构")
    void pagesStudents() {
        when(teachingClassService.require(CLASS_ID)).thenReturn(teachingClass(10));
        when(enrollmentMapper.countStudents(CLASS_ID, "林")).thenReturn(1L);
        EnrollmentStudent row = new EnrollmentStudent();
        row.setEnrollmentId("enr-1");
        row.setStudentId("s-1");
        row.setStudentNo("20240101");
        row.setStudentName("林于安");
        when(enrollmentMapper.selectStudents(CLASS_ID, "林", 0, 20)).thenReturn(List.of(row));

        PageResult<EnrollmentStudentView> page = enrollmentService.students(CLASS_ID, " 林 ",
                new PageQuery(1, 20));

        assertThat(page.total()).isEqualTo(1);
        assertThat(page.items().get(0).studentNo()).isEqualTo("20240101");
        assertThat(page.items().get(0).studentName()).isEqualTo("林于安");
    }
}
