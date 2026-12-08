package com.campus.modules.academic.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.academic.dto.CalendarOverrideRequest;
import com.campus.modules.academic.dto.PeriodRequest;
import com.campus.modules.academic.dto.SemesterCreateRequest;
import com.campus.modules.academic.dto.SemesterView;
import com.campus.modules.academic.mapper.AcademicPeriodMapper;
import com.campus.modules.academic.mapper.CalendarOverrideMapper;
import com.campus.modules.academic.mapper.SemesterMapper;
import com.campus.modules.academic.model.AcademicPeriod;
import com.campus.modules.academic.model.Semester;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 学期 / 节次 / 校历的业务校验（Mapper 与学期读取用替身，不连数据库）。
 */
@ExtendWith(MockitoExtension.class)
class AcademicMasterDataServiceTest {

    private static final String SEMESTER_ID = "sem-01";
    private static final LocalDate START = LocalDate.of(2026, 9, 7);
    private static final LocalDate END = LocalDate.of(2027, 1, 10);
    private static final Actor ACTOR = new Actor("academic-01", "academic", "s-1", List.of(), Set.of());

    @Mock
    private SemesterMapper semesterMapper;

    @Mock
    private AcademicPeriodMapper periodMapper;

    @Mock
    private CalendarOverrideMapper overrideMapper;

    @Mock
    private SemesterService semesterServiceStub;

    private SemesterService semesterService;
    private AcademicPeriodService periodService;
    private CalendarService calendarService;
    private Semester semester;

    @BeforeEach
    void setUp() {
        semesterService = new SemesterService(semesterMapper, new TeachingWeekCalculator());
        periodService = new AcademicPeriodService(periodMapper, semesterServiceStub);
        calendarService = new CalendarService(overrideMapper, semesterServiceStub);
        semester = new Semester();
        semester.setId(SEMESTER_ID);
        semester.setSemesterCode("2026-2027-1");
        semester.setName("2026-2027 学年第一学期");
        semester.setStartDate(START);
        semester.setEndDate(END);
        semester.setEnabled(true);
    }

    private void stubSemester() {
        when(semesterServiceStub.require(SEMESTER_ID)).thenReturn(semester);
    }

    @Nested
    @DisplayName("学期")
    class SemesterRules {

        @Test
        @DisplayName("开始日期必须是星期一")
        void requiresMondayStart() {
            var request = new SemesterCreateRequest("2026-2027-1", "第一学期",
                    LocalDate.of(2026, 9, 8), END, true);

            assertThatThrownBy(() -> semesterService.create(request, ACTOR))
                    .isInstanceOf(BizException.class)
                    .extracting(e -> ((BizException) e).code())
                    .isEqualTo(ErrorCode.PARAM_INVALID);
            verify(semesterMapper, never()).insert(any());
        }

        @Test
        @DisplayName("结束日期不能早于开始日期")
        void requiresDateOrder() {
            var request = new SemesterCreateRequest("2026-2027-1", "第一学期", START, START.minusDays(7), true);

            assertThatThrownBy(() -> semesterService.create(request, ACTOR))
                    .isInstanceOf(BizException.class)
                    .extracting(e -> ((BizException) e).code())
                    .isEqualTo(ErrorCode.PARAM_INVALID);
        }

        @Test
        @DisplayName("学期编码重复时拒绝创建")
        void rejectsDuplicateCode() {
            when(semesterMapper.countByCode("2026-2027-1", null)).thenReturn(1L);
            var request = new SemesterCreateRequest("2026-2027-1", "第一学期", START, END, true);

            assertThatThrownBy(() -> semesterService.create(request, ACTOR))
                    .isInstanceOf(BizException.class)
                    .extracting(e -> ((BizException) e).code())
                    .isEqualTo(ErrorCode.BIZ_CONFLICT_STATE);
            verify(semesterMapper, never()).insert(any());
        }

        @Test
        @DisplayName("创建成功：编码转大写，周次由日期推导")
        void createsSemester() {
            when(semesterMapper.countByCode("2026-2027-1", null)).thenReturn(0L);
            when(semesterMapper.insert(any(Semester.class))).thenReturn(1);
            var request = new SemesterCreateRequest(" 2026-2027-1 ", "第一学期", START, END, null);

            SemesterView view = semesterService.create(request, ACTOR);

            assertThat(view.semesterCode()).isEqualTo("2026-2027-1");
            assertThat(view.totalWeeks()).isEqualTo(18);
            assertThat(view.enabled()).isTrue();
            assertThat(view.id()).isNotBlank();
        }

        @Test
        @DisplayName("学期不存在时返回 404")
        void detailMissing() {
            when(semesterMapper.selectById("nope")).thenReturn(null);

            assertThatThrownBy(() -> semesterService.detail("nope"))
                    .isInstanceOf(BizException.class)
                    .extracting(e -> ((BizException) e).code())
                    .isEqualTo(ErrorCode.BIZ_NOT_FOUND);
        }
    }

    @Nested
    @DisplayName("节次")
    class PeriodRules {

        @Test
        @DisplayName("开始时间必须早于结束时间")
        void requiresTimeOrder() {
            stubSemester();
            var request = new PeriodRequest(1, "第 1 节", LocalTime.of(10, 0), LocalTime.of(9, 40));

            assertThatThrownBy(() -> periodService.create(SEMESTER_ID, request, ACTOR))
                    .isInstanceOf(BizException.class)
                    .extracting(e -> ((BizException) e).code())
                    .isEqualTo(ErrorCode.PARAM_INVALID);
            verify(periodMapper, never()).insert(any());
        }

        @Test
        @DisplayName("同一学期节次编号唯一")
        void rejectsDuplicatePeriodNo() {
            stubSemester();
            when(periodMapper.countByPeriodNo(SEMESTER_ID, 1, null)).thenReturn(1L);
            var request = new PeriodRequest(1, "第 1 节", LocalTime.of(8, 0), LocalTime.of(9, 40));

            assertThatThrownBy(() -> periodService.create(SEMESTER_ID, request, ACTOR))
                    .isInstanceOf(BizException.class)
                    .extracting(e -> ((BizException) e).code())
                    .isEqualTo(ErrorCode.BIZ_CONFLICT_STATE);
            verify(periodMapper, never()).insert(any());
        }

        @Test
        @DisplayName("已有课次时禁止删除节次")
        void refusesDeleteWhenSemesterHasSessions() {
            stubSemester();
            when(periodMapper.selectById("p-1")).thenReturn(period("p-1", 1));
            when(periodMapper.countClassSessionsOfSemester(SEMESTER_ID)).thenReturn(3L);

            assertThatThrownBy(() -> periodService.delete(SEMESTER_ID, "p-1", ACTOR))
                    .isInstanceOf(BizException.class)
                    .extracting(e -> ((BizException) e).code())
                    .isEqualTo(ErrorCode.BIZ_CONFLICT_STATE);
            verify(periodMapper, never()).deleteById(anyString());
        }

        @Test
        @DisplayName("学期内无课次时允许删除")
        void deletesWhenNoSessions() {
            stubSemester();
            when(periodMapper.selectById("p-1")).thenReturn(period("p-1", 1));
            when(periodMapper.countClassSessionsOfSemester(SEMESTER_ID)).thenReturn(0L);
            when(periodMapper.deleteById("p-1")).thenReturn(1);

            periodService.delete(SEMESTER_ID, "p-1", ACTOR);

            verify(periodMapper).deleteById("p-1");
        }

        @Test
        @DisplayName("节次不属于该学期时按不存在处理")
        void rejectsForeignPeriod() {
            stubSemester();
            AcademicPeriod other = period("p-2", 2);
            other.setSemesterId("sem-other");
            when(periodMapper.selectById("p-2")).thenReturn(other);

            assertThatThrownBy(() -> periodService.delete(SEMESTER_ID, "p-2", ACTOR))
                    .isInstanceOf(BizException.class)
                    .extracting(e -> ((BizException) e).code())
                    .isEqualTo(ErrorCode.BIZ_NOT_FOUND);
        }
    }

    @Nested
    @DisplayName("校历")
    class CalendarRules {

        @Test
        @DisplayName("调整日期必须落在学期范围内")
        void requiresDateWithinSemester() {
            stubSemester();
            var request = new CalendarOverrideRequest(END.plusDays(3), "HOLIDAY", null, "校庆");

            assertThatThrownBy(() -> calendarService.create(SEMESTER_ID, request, ACTOR))
                    .isInstanceOf(BizException.class)
                    .extracting(e -> ((BizException) e).code())
                    .isEqualTo(ErrorCode.PARAM_INVALID);
        }

        @Test
        @DisplayName("类型只能是 HOLIDAY 或 MAKEUP")
        void rejectsUnknownType() {
            stubSemester();
            var request = new CalendarOverrideRequest(START.plusDays(10), "VACATION", null, null);

            assertThatThrownBy(() -> calendarService.create(SEMESTER_ID, request, ACTOR))
                    .isInstanceOf(BizException.class)
                    .extracting(e -> ((BizException) e).code())
                    .isEqualTo(ErrorCode.PARAM_INVALID);
        }

        @Test
        @DisplayName("同一学期同一日期不允许重复配置")
        void rejectsDuplicateDate() {
            stubSemester();
            LocalDate holiday = START.plusDays(30);
            when(overrideMapper.countByBizDate(SEMESTER_ID, holiday, null)).thenReturn(1L);
            var request = new CalendarOverrideRequest(holiday, "holiday", null, "停课");

            assertThatThrownBy(() -> calendarService.create(SEMESTER_ID, request, ACTOR))
                    .isInstanceOf(BizException.class)
                    .extracting(e -> ((BizException) e).code())
                    .isEqualTo(ErrorCode.BIZ_CONFLICT_STATE);
            verify(overrideMapper, never()).insert(any());
        }

        @Test
        @DisplayName("MAKEUP 必须填写补课日期")
        void requiresReplacementForMakeup() {
            stubSemester();
            var request = new CalendarOverrideRequest(START.plusDays(40), "MAKEUP", null, "国庆调休");

            assertThatThrownBy(() -> calendarService.create(SEMESTER_ID, request, ACTOR))
                    .isInstanceOf(BizException.class)
                    .extracting(e -> ((BizException) e).code())
                    .isEqualTo(ErrorCode.PARAM_INVALID);
        }

        @Test
        @DisplayName("HOLIDAY 不允许填写补课日期")
        void rejectsReplacementForHoliday() {
            stubSemester();
            var request = new CalendarOverrideRequest(START.plusDays(40), "HOLIDAY", START.plusDays(41), "停课");

            assertThatThrownBy(() -> calendarService.create(SEMESTER_ID, request, ACTOR))
                    .isInstanceOf(BizException.class)
                    .extracting(e -> ((BizException) e).code())
                    .isEqualTo(ErrorCode.PARAM_INVALID);
        }

        @Test
        @DisplayName("同一补课日期不能被两条调休占用")
        void rejectsDuplicateReplacementDate() {
            stubSemester();
            LocalDate bizDate = START.plusDays(40);
            LocalDate replacement = START.plusDays(41);
            lenient().when(overrideMapper.countByReplacementDate(eq(SEMESTER_ID), eq(replacement), isNull()))
                    .thenReturn(1L);
            var request = new CalendarOverrideRequest(bizDate, "MAKEUP", replacement, "调休");

            assertThatThrownBy(() -> calendarService.create(SEMESTER_ID, request, ACTOR))
                    .isInstanceOf(BizException.class)
                    .extracting(e -> ((BizException) e).code())
                    .isEqualTo(ErrorCode.BIZ_CONFLICT_STATE);
        }
    }

    private AcademicPeriod period(String id, int periodNo) {
        AcademicPeriod period = new AcademicPeriod();
        period.setId(id);
        period.setSemesterId(SEMESTER_ID);
        period.setPeriodNo(periodNo);
        period.setName("第 " + periodNo + " 节");
        period.setStartTime(LocalTime.of(8, 0));
        period.setEndTime(LocalTime.of(9, 40));
        return period;
    }
}
