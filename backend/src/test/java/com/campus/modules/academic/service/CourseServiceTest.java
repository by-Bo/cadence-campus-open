package com.campus.modules.academic.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.academic.dto.CourseCreateRequest;
import com.campus.modules.academic.dto.CourseUpdateRequest;
import com.campus.modules.academic.dto.CourseView;
import com.campus.modules.academic.mapper.CourseMapper;
import com.campus.modules.academic.model.Course;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * A11 课程管理的业务校验（Mapper 用替身）。
 */
@ExtendWith(MockitoExtension.class)
class CourseServiceTest {

    private static final Actor ACTOR = new Actor("academic-01", "academic", "s-1", List.of(), Set.of());

    @Mock
    private CourseMapper courseMapper;

    private CourseService courseService;

    @BeforeEach
    void setUp() {
        courseService = new CourseService(courseMapper);
    }

    private Course course(boolean enabled) {
        Course course = new Course();
        course.setId("crs-1");
        course.setCourseCode("SE301");
        course.setName("软件工程");
        course.setCredits(new BigDecimal("3.00"));
        course.setEnabled(enabled);
        return course;
    }

    @Test
    @DisplayName("创建课程成功，编码转大写且默认启用")
    void createsCourse() {
        when(courseMapper.countByCode("SE301", null)).thenReturn(0L);
        when(courseMapper.insert(any(Course.class))).thenReturn(1);

        CourseView view = courseService.create(
                new CourseCreateRequest(" se301 ", "软件工程", new BigDecimal("3"), null), ACTOR);

        assertThat(view.courseCode()).isEqualTo("SE301");
        assertThat(view.courseName()).isEqualTo("软件工程");
        assertThat(view.credits()).isEqualByComparingTo("3");
        assertThat(view.status()).isEqualTo("ENABLED");
        assertThat(view.id()).isNotBlank();
    }

    @Test
    @DisplayName("重复课程编码被拒绝")
    void rejectsDuplicateCode() {
        when(courseMapper.countByCode("SE301", null)).thenReturn(1L);

        assertThatThrownBy(() -> courseService.create(
                new CourseCreateRequest("SE301", "软件工程", new BigDecimal("3"), null), ACTOR))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).code())
                .isEqualTo(ErrorCode.BIZ_CONFLICT_STATE);
        verify(courseMapper, never()).insert(any());
    }

    @Test
    @DisplayName("学分小于 0.5 被拒绝")
    void rejectsCreditsTooSmall() {
        assertThatThrownBy(() -> courseService.create(
                new CourseCreateRequest("SE301", "软件工程", new BigDecimal("0.4"), null), ACTOR))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).code())
                .isEqualTo(ErrorCode.PARAM_INVALID);
        verify(courseMapper, never()).insert(any());
    }

    @Test
    @DisplayName("学分大于 30 被拒绝")
    void rejectsCreditsTooLarge() {
        assertThatThrownBy(() -> courseService.create(
                new CourseCreateRequest("SE301", "软件工程", new BigDecimal("30.5"), null), ACTOR))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).code())
                .isEqualTo(ErrorCode.PARAM_INVALID);
    }

    @Test
    @DisplayName("学分不是 0.5 的倍数被拒绝")
    void rejectsCreditsNotStepOfHalf() {
        assertThatThrownBy(() -> courseService.create(
                new CourseCreateRequest("SE301", "软件工程", new BigDecimal("3.3"), null), ACTOR))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).code())
                .isEqualTo(ErrorCode.PARAM_INVALID);
    }

    @Test
    @DisplayName("修改课程只能改名称与学分，编码不变")
    void updatesNameAndCreditsOnly() {
        when(courseMapper.selectById("crs-1")).thenReturn(course(true));
        when(courseMapper.update(any(Course.class))).thenReturn(1);

        CourseView view = courseService.update("crs-1",
                new CourseUpdateRequest("软件工程（进阶）", new BigDecimal("4")), ACTOR);

        assertThat(view.courseCode()).isEqualTo("SE301");
        assertThat(view.courseName()).isEqualTo("软件工程（进阶）");
        assertThat(view.credits()).isEqualByComparingTo("4");
    }

    @Test
    @DisplayName("修改时不允许把课程名称改为空")
    void rejectsBlankNameOnUpdate() {
        when(courseMapper.selectById("crs-1")).thenReturn(course(true));

        assertThatThrownBy(() -> courseService.update("crs-1",
                new CourseUpdateRequest("   ", null), ACTOR))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).code())
                .isEqualTo(ErrorCode.PARAM_INVALID);
        verify(courseMapper, never()).update(any());
    }

    @Test
    @DisplayName("仍有教学班引用时禁止停用课程")
    void refusesDisableWhenReferenced() {
        when(courseMapper.selectById("crs-1")).thenReturn(course(true));
        when(courseMapper.countTeachingClasses("crs-1")).thenReturn(2L);

        assertThatThrownBy(() -> courseService.disable("crs-1", ACTOR))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).code())
                .isEqualTo(ErrorCode.BIZ_CONFLICT_STATE);
        verify(courseMapper, never()).updateEnabled(anyString(), anyBoolean(), anyString());
    }

    @Test
    @DisplayName("停用课程成功；重复停用按幂等处理")
    void disablesCourseIdempotently() {
        when(courseMapper.selectById("crs-1")).thenReturn(course(true));
        when(courseMapper.countTeachingClasses("crs-1")).thenReturn(0L);
        when(courseMapper.updateEnabled(eq("crs-1"), eq(false), anyString())).thenReturn(1);

        CourseView first = courseService.disable("crs-1", ACTOR);
        assertThat(first.status()).isEqualTo("DISABLED");

        when(courseMapper.selectById("crs-1")).thenReturn(course(false));
        CourseView second = courseService.disable("crs-1", ACTOR);
        assertThat(second.status()).isEqualTo("DISABLED");
        verify(courseMapper).updateEnabled(eq("crs-1"), eq(false), anyString());
    }

    @Test
    @DisplayName("不存在的课程返回统一 404")
    void detailMissingCourse() {
        when(courseMapper.selectById("nope")).thenReturn(null);

        assertThatThrownBy(() -> courseService.detail("nope"))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).code())
                .isEqualTo(ErrorCode.BIZ_NOT_FOUND);
    }

    @Test
    @DisplayName("课程列表按状态筛选并返回分页结构")
    void pagesCoursesByStatus() {
        when(courseMapper.countPage("SE", true)).thenReturn(1L);
        when(courseMapper.selectPage("SE", true, 0, 20)).thenReturn(List.of(course(true)));

        PageResult<CourseView> page = courseService.page(" SE ", "enabled", new PageQuery(1, 20));

        assertThat(page.total()).isEqualTo(1);
        assertThat(page.items()).hasSize(1);
        assertThat(page.items().get(0).status()).isEqualTo("ENABLED");
    }

    @Test
    @DisplayName("非法状态值被拒绝")
    void rejectsUnknownStatusFilter() {
        assertThatThrownBy(() -> courseService.page(null, "ARCHIVED", new PageQuery(1, 20)))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).code())
                .isEqualTo(ErrorCode.PARAM_INVALID);
    }
}
