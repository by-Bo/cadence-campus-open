package com.campus.modules.academic.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.exception.BizException;
import com.campus.common.util.Ids;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.academic.dto.CourseCreateRequest;
import com.campus.modules.academic.dto.CourseUpdateRequest;
import com.campus.modules.academic.dto.CourseView;
import com.campus.modules.academic.mapper.CourseMapper;
import com.campus.modules.academic.model.Course;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 课程管理（A11）。
 *
 * <p>规则：编码去空格转大写、创建后不可修改；学分 0.5–30 且为 0.5 的倍数（{@link BigDecimal} 校验）；
 * 课程不物理删除，只用 {@code enabled} 停用；停用前必须没有教学班引用。</p>
 */
@Service
public class CourseService {

    static final BigDecimal MIN_CREDITS = new BigDecimal("0.5");
    static final BigDecimal MAX_CREDITS = new BigDecimal("30");
    private static final BigDecimal CREDIT_STEP = new BigDecimal("0.5");
    private static final String STATUS_ENABLED = "ENABLED";
    private static final String STATUS_DISABLED = "DISABLED";

    private final CourseMapper courseMapper;

    public CourseService(CourseMapper courseMapper) {
        this.courseMapper = courseMapper;
    }

    @Transactional(readOnly = true)
    public PageResult<CourseView> page(String keyword, String status, PageQuery query) {
        String normalizedKeyword = keyword == null || keyword.isBlank() ? null : keyword.trim();
        Boolean enabled = parseStatus(status);
        long total = courseMapper.countPage(normalizedKeyword, enabled);
        List<CourseView> items = total == 0
                ? List.of()
                : courseMapper.selectPage(normalizedKeyword, enabled, query.offset(), query.size())
                        .stream()
                        .map(this::toView)
                        .toList();
        return PageResult.of(items, total, query);
    }

    @Transactional(readOnly = true)
    public CourseView detail(String id) {
        return toView(require(id));
    }

    @Transactional(rollbackFor = Exception.class)
    public CourseView create(CourseCreateRequest request, Actor actor) {
        String code = normalizeCode(request.courseCode());
        String name = requireName(request.courseName());
        BigDecimal credits = validateCredits(request.credits());
        if (courseMapper.countByCode(code, null) > 0) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "课程编码已存在：" + code);
        }

        Course course = new Course();
        course.setId(Ids.next());
        course.setCourseCode(code);
        course.setName(name);
        course.setCredits(credits);
        course.setEnabled(request.enabled() == null || request.enabled());
        course.setCreatedBy(actorId(actor));
        course.setUpdatedBy(actorId(actor));
        if (courseMapper.insert(course) != 1) {
            throw new BizException(ErrorCode.SYS_INTERNAL, "课程写入失败");
        }
        return toView(course);
    }

    @Transactional(rollbackFor = Exception.class)
    public CourseView update(String id, CourseUpdateRequest request, Actor actor) {
        Course course = require(id);
        if (request.courseName() != null) {
            course.setName(requireName(request.courseName()));
        }
        if (request.credits() != null) {
            course.setCredits(validateCredits(request.credits()));
        }
        course.setUpdatedBy(actorId(actor));
        if (courseMapper.update(course) != 1) {
            throw new BizException(ErrorCode.SYS_INTERNAL, "课程更新失败");
        }
        return toView(course);
    }

    /**
     * 停用课程：不物理删除；已有教学班引用时拒绝。
     * 已停用课程重复停用按幂等成功处理，不产生数据变化。
     */
    @Transactional(rollbackFor = Exception.class)
    public CourseView disable(String id, Actor actor) {
        Course course = require(id);
        if (!course.isEnabled()) {
            return toView(course);
        }
        long classes = courseMapper.countTeachingClasses(id);
        if (classes > 0) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                    "该课程仍有 " + classes + " 个教学班引用，不能停用");
        }
        if (courseMapper.updateEnabled(id, false, actorId(actor)) != 1) {
            throw new BizException(ErrorCode.SYS_INTERNAL, "课程停用失败");
        }
        course.setEnabled(false);
        return toView(course);
    }

    /** 供本模块其它服务校验课程存在性。 */
    @Transactional(readOnly = true)
    public Course require(String id) {
        Course course = id == null ? null : courseMapper.selectById(id);
        if (course == null) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND, "课程不存在：" + id);
        }
        return course;
    }

    private CourseView toView(Course course) {
        return new CourseView(course.getId(), course.getCourseCode(), course.getName(),
                course.getCredits(), statusOf(course.isEnabled()),
                course.getCreatedAt(), course.getUpdatedAt());
    }

    private String statusOf(boolean enabled) {
        return enabled ? STATUS_ENABLED : STATUS_DISABLED;
    }

    private Boolean parseStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        String normalized = status.trim().toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case STATUS_ENABLED, "ENABLE", "TRUE" -> Boolean.TRUE;
            case STATUS_DISABLED, "DISABLE", "FALSE" -> Boolean.FALSE;
            default -> throw new BizException(ErrorCode.PARAM_INVALID,
                    "课程状态只能是 ENABLED 或 DISABLED：" + status);
        };
    }

    private String normalizeCode(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "课程编码不能为空");
        }
        String code = raw.trim().toUpperCase(Locale.ROOT);
        if (code.length() > 64) {
            throw new BizException(ErrorCode.PARAM_INVALID, "课程编码长度不能超过 64");
        }
        return code;
    }

    private String requireName(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "课程名称不能为空");
        }
        String name = raw.trim();
        if (name.length() > 128) {
            throw new BizException(ErrorCode.PARAM_INVALID, "课程名称长度不能超过 128");
        }
        return name;
    }

    private BigDecimal validateCredits(BigDecimal credits) {
        if (credits == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "学分不能为空");
        }
        if (credits.compareTo(MIN_CREDITS) < 0 || credits.compareTo(MAX_CREDITS) > 0) {
            throw new BizException(ErrorCode.PARAM_INVALID, "学分必须在 0.5 至 30 之间：" + credits.toPlainString());
        }
        if (credits.remainder(CREDIT_STEP).compareTo(BigDecimal.ZERO) != 0) {
            throw new BizException(ErrorCode.PARAM_INVALID, "学分必须是 0.5 的倍数：" + credits.toPlainString());
        }
        return credits;
    }

    private String actorId(Actor actor) {
        return actor == null ? null : actor.accountId();
    }
}
