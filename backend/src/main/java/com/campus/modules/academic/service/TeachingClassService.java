package com.campus.modules.academic.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.exception.BizException;
import com.campus.common.util.Ids;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.academic.dto.TeachingClassCreateRequest;
import com.campus.modules.academic.dto.TeachingClassUpdateRequest;
import com.campus.modules.academic.dto.TeachingClassView;
import com.campus.modules.academic.mapper.EnrollmentMapper;
import com.campus.modules.academic.mapper.TeachingClassMapper;
import com.campus.modules.academic.model.Course;
import com.campus.modules.academic.model.TeachingClass;
import com.campus.modules.academic.model.TeachingClassSummary;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 教学班管理（A12）。
 *
 * <p>教学班 = 某课程在某学期下的一次开课实例，编码在学期内唯一。
 * 表没有状态列，因此不提供"开课/结束"状态流转；容量可选（NULL 表示不限制）。</p>
 */
@Service
public class TeachingClassService {

    private final TeachingClassMapper teachingClassMapper;
    private final EnrollmentMapper enrollmentMapper;
    private final SemesterService semesterService;
    private final CourseService courseService;

    public TeachingClassService(TeachingClassMapper teachingClassMapper,
                                EnrollmentMapper enrollmentMapper,
                                SemesterService semesterService,
                                CourseService courseService) {
        this.teachingClassMapper = teachingClassMapper;
        this.enrollmentMapper = enrollmentMapper;
        this.semesterService = semesterService;
        this.courseService = courseService;
    }

    @Transactional(readOnly = true)
    public PageResult<TeachingClassView> page(String semesterId, String courseId, String keyword,
                                              PageQuery query) {
        String normalizedKeyword = keyword == null || keyword.isBlank() ? null : keyword.trim();
        String normalizedSemester = blankToNull(semesterId);
        String normalizedCourse = blankToNull(courseId);
        long total = teachingClassMapper.countPage(normalizedSemester, normalizedCourse, normalizedKeyword);
        List<TeachingClassView> items = total == 0
                ? List.of()
                : teachingClassMapper.selectPage(normalizedSemester, normalizedCourse,
                                normalizedKeyword, query.offset(), query.size())
                        .stream()
                        .map(this::toView)
                        .toList();
        return PageResult.of(items, total, query);
    }

    @Transactional(readOnly = true)
    public TeachingClassView detail(String id) {
        TeachingClassSummary summary = teachingClassMapper.selectSummaryById(id);
        if (summary == null) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND, "教学班不存在：" + id);
        }
        return toView(summary);
    }

    @Transactional(rollbackFor = Exception.class)
    public TeachingClassView create(TeachingClassCreateRequest request, Actor actor) {
        String semesterId = requireText(request.semesterId(), "学期不能为空");
        String courseId = requireText(request.courseId(), "课程不能为空");
        String classCode = normalizeCode(request.classCode());
        String teacherId = requireText(request.teacherId(), "任课教师不能为空");

        semesterService.require(semesterId);
        Course course = courseService.require(courseId);
        if (!course.isEnabled()) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                    "课程已停用，不能创建新的教学班：" + course.getCourseCode());
        }
        requireEnabledTeacher(teacherId);
        requirePositiveCapacity(request.capacity());
        if (teachingClassMapper.countByCode(semesterId, classCode, null) > 0) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                    "该学期已存在教学班编码：" + classCode);
        }

        TeachingClass teachingClass = new TeachingClass();
        teachingClass.setId(Ids.next());
        teachingClass.setSemesterId(semesterId);
        teachingClass.setCourseId(courseId);
        teachingClass.setTeacherId(teacherId);
        teachingClass.setClassCode(classCode);
        teachingClass.setCapacity(request.capacity());
        teachingClass.setCreatedBy(actorId(actor));
        teachingClass.setUpdatedBy(actorId(actor));
        if (teachingClassMapper.insert(teachingClass) != 1) {
            throw new BizException(ErrorCode.SYS_INTERNAL, "教学班写入失败");
        }
        return detail(teachingClass.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public TeachingClassView update(String id, TeachingClassUpdateRequest request, Actor actor) {
        TeachingClass teachingClass = require(id);
        if (request.teacherId() != null) {
            String teacherId = requireText(request.teacherId(), "任课教师不能为空");
            requireEnabledTeacher(teacherId);
            teachingClass.setTeacherId(teacherId);
        }
        if (request.capacity() != null) {
            requirePositiveCapacity(request.capacity());
            long current = enrollmentMapper.countByClass(id);
            if (request.capacity() < current) {
                throw new BizException(ErrorCode.PARAM_INVALID,
                        "容量不能小于当前在册人数 " + current);
            }
            teachingClass.setCapacity(request.capacity());
        }
        teachingClass.setUpdatedBy(actorId(actor));
        if (teachingClassMapper.update(teachingClass) != 1) {
            throw new BizException(ErrorCode.SYS_INTERNAL, "教学班更新失败");
        }
        return detail(id);
    }

    /** 教学班存在性校验（不加锁）。 */
    @Transactional(readOnly = true)
    public TeachingClass require(String id) {
        TeachingClass teachingClass = id == null ? null : teachingClassMapper.selectById(id);
        if (teachingClass == null) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND, "教学班不存在：" + id);
        }
        return teachingClass;
    }

    /** 教学班存在性校验，并对该行加锁（名单变更时串行化容量判断）。 */
    public TeachingClass lock(String id) {
        TeachingClass teachingClass = id == null ? null : teachingClassMapper.selectForUpdate(id);
        if (teachingClass == null) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND, "教学班不存在：" + id);
        }
        return teachingClass;
    }

    /**
     * 教师账号必须存在且启用。
     * 身份主数据归属成员 1；本模块只做只读校验，不实现身份服务。
     */
    void requireEnabledTeacher(String teacherId) {
        if (teachingClassMapper.countEnabledAccount(teacherId) == 0) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND,
                    "任课教师账号不存在或已停用：" + teacherId);
        }
    }

    /**
     * 容量必须为正数；null 表示不限制容量（兼容历史数据与前端暂未提供容量的情况）。
     */
    void requirePositiveCapacity(Integer capacity) {
        if (capacity != null && capacity <= 0) {
            throw new BizException(ErrorCode.PARAM_INVALID, "教学班容量必须大于 0：" + capacity);
        }
    }

    private TeachingClassView toView(TeachingClassSummary summary) {        return new TeachingClassView(summary.getId(), summary.getClassCode(),
                summary.getSemesterId(), summary.getSemesterName(), summary.isSemesterEnabled(),
                summary.getCourseId(), summary.getCourseCode(), summary.getCourseName(),
                summary.isCourseEnabled(),
                summary.getTeacherId(), summary.getTeacherName(),
                summary.getCapacity(), summary.getStudentCount(),
                summary.getCreatedAt(), summary.getUpdatedAt());
    }

    private String normalizeCode(String raw) {
        String code = requireText(raw, "教学班编码不能为空").toUpperCase(Locale.ROOT);
        if (code.length() > 64) {
            throw new BizException(ErrorCode.PARAM_INVALID, "教学班编码长度不能超过 64");
        }
        return code;
    }

    private String requireText(String raw, String message) {
        if (raw == null || raw.isBlank()) {
            throw new BizException(ErrorCode.PARAM_INVALID, message);
        }
        return raw.trim();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String actorId(Actor actor) {
        return actor == null ? null : actor.accountId();
    }
}
