package com.campus.modules.academic.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.exception.BizException;
import com.campus.common.util.Ids;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.academic.dto.EnrollmentAddRequest;
import com.campus.modules.academic.dto.EnrollmentBatchRequest;
import com.campus.modules.academic.dto.EnrollmentBatchResult;
import com.campus.modules.academic.dto.EnrollmentStudentView;
import com.campus.modules.academic.mapper.EnrollmentMapper;
import com.campus.modules.academic.model.EnrollmentStudent;
import com.campus.modules.academic.model.Semester;
import com.campus.modules.academic.model.TeachingClass;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 教学班学生名单（当前有效关系）。
 *
 * <p>并发与容量：所有变更先 {@code SELECT ... FOR UPDATE} 锁教学班行，再查人数、再写入，
 * 从而串行化同一教学班的并发加人；不引入 Redis 或全局锁。</p>
 *
 * <p>移出学生只删除 {@code acad_enrollment} 当前关系，不触碰成绩与考勤：
 * 两张历史表都没有指向 enrollment 的外键，因此不存在级联删除风险。</p>
 */
@Service
public class EnrollmentService {

    static final int MAX_BATCH_SIZE = 200;

    private final EnrollmentMapper enrollmentMapper;
    private final TeachingClassService teachingClassService;
    private final SemesterService semesterService;

    public EnrollmentService(EnrollmentMapper enrollmentMapper,
                             TeachingClassService teachingClassService,
                             SemesterService semesterService) {
        this.enrollmentMapper = enrollmentMapper;
        this.teachingClassService = teachingClassService;
        this.semesterService = semesterService;
    }

    @Transactional(readOnly = true)
    public PageResult<EnrollmentStudentView> students(String teachingClassId, String keyword,
                                                       PageQuery query) {
        teachingClassService.require(teachingClassId);
        String normalizedKeyword = keyword == null || keyword.isBlank() ? null : keyword.trim();
        long total = enrollmentMapper.countStudents(teachingClassId, normalizedKeyword);
        List<EnrollmentStudentView> items = total == 0
                ? List.of()
                : enrollmentMapper.selectStudents(teachingClassId, normalizedKeyword,
                                query.offset(), query.size())
                        .stream()
                        .map(this::toView)
                        .toList();
        return PageResult.of(items, total, query);
    }

    @Transactional(rollbackFor = Exception.class)
    public EnrollmentBatchResult addStudent(String teachingClassId, EnrollmentAddRequest request,
                                            Actor actor) {
        String studentId = request.studentId() == null ? null : request.studentId().trim();
        if (studentId == null || studentId.isEmpty()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "学生 ID 不能为空");
        }
        TeachingClass teachingClass = teachingClassService.lock(teachingClassId);
        requireSemesterActive(teachingClass);
        requireStudentsExist(List.of(studentId));

        if (enrollmentMapper.countByStudent(teachingClassId, studentId) > 0) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                    "该学生已在本教学班名单中：" + studentId);
        }
        requireCapacity(teachingClass, 1);
        if (enrollmentMapper.insert(Ids.next(), teachingClassId, studentId, actorId(actor)) != 1) {
            throw new BizException(ErrorCode.SYS_INTERNAL, "名单写入失败");
        }
        return new EnrollmentBatchResult(1, enrollmentMapper.countByClass(teachingClassId));
    }

    @Transactional(rollbackFor = Exception.class)
    public EnrollmentBatchResult addStudents(String teachingClassId, EnrollmentBatchRequest request,
                                             Actor actor) {
        List<String> studentIds = normalizeBatch(request == null ? null : request.studentIds());
        TeachingClass teachingClass = teachingClassService.lock(teachingClassId);
        requireSemesterActive(teachingClass);
        requireStudentsExist(studentIds);

        List<String> alreadyEnrolled = enrollmentMapper
                .selectEnrolledStudentIds(teachingClassId, studentIds);
        if (!alreadyEnrolled.isEmpty()) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                    "以下学生已在本教学班名单中：" + summarize(alreadyEnrolled));
        }
        requireCapacity(teachingClass, studentIds.size());

        for (String studentId : studentIds) {
            if (enrollmentMapper.insert(Ids.next(), teachingClassId, studentId, actorId(actor)) != 1) {
                throw new BizException(ErrorCode.SYS_INTERNAL, "名单写入失败：" + studentId);
            }
        }
        return new EnrollmentBatchResult(studentIds.size(),
                enrollmentMapper.countByClass(teachingClassId));
    }

    /**
     * 移出学生：只删当前名单关系。
     * 删除后该行不存在，审计列无处可写，故方法保留 {@code actor} 仅为统一的写入口签名。
     */
    @Transactional(rollbackFor = Exception.class)
    public void removeStudent(String teachingClassId, String studentId, Actor actor) {
        if (studentId == null || studentId.isBlank()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "学生 ID 不能为空");
        }
        teachingClassService.lock(teachingClassId);
        if (enrollmentMapper.countByStudent(teachingClassId, studentId.trim()) == 0) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND, "该学生不在本教学班名单中：" + studentId);
        }
        if (enrollmentMapper.deleteByStudent(teachingClassId, studentId.trim()) != 1) {
            throw new BizException(ErrorCode.SYS_INTERNAL, "名单删除失败");
        }
    }

    private List<String> normalizeBatch(List<String> rawIds) {
        if (rawIds == null || rawIds.isEmpty()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "学生名单不能为空");
        }
        if (rawIds.size() > MAX_BATCH_SIZE) {
            throw new BizException(ErrorCode.PARAM_INVALID,
                    "一次最多添加 " + MAX_BATCH_SIZE + " 名学生，本次 " + rawIds.size() + " 名");
        }
        Set<String> unique = new LinkedHashSet<>();
        List<String> duplicated = new ArrayList<>();
        for (String raw : rawIds) {
            if (raw == null || raw.isBlank()) {
                throw new BizException(ErrorCode.PARAM_INVALID, "学生 ID 不能包含空值");
            }
            String id = raw.trim();
            if (!unique.add(id)) {
                duplicated.add(id);
            }
        }
        if (!duplicated.isEmpty()) {
            throw new BizException(ErrorCode.PARAM_INVALID,
                    "请求中存在重复学生：" + summarize(duplicated));
        }
        return new ArrayList<>(unique);
    }

    private void requireStudentsExist(List<String> studentIds) {
        List<String> existing = enrollmentMapper.selectEnabledAccountIds(studentIds);
        Set<String> existingSet = new HashSet<>(existing);
        List<String> missing = studentIds.stream().filter(id -> !existingSet.contains(id)).toList();
        if (!missing.isEmpty()) {
            throw new BizException(ErrorCode.PARAM_INVALID,
                    "以下学生账号不存在或已停用：" + summarize(missing));
        }
    }

    private void requireSemesterActive(TeachingClass teachingClass) {
        Semester semester = semesterService.require(teachingClass.getSemesterId());
        if (!semester.isEnabled()) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                    "学期已停用，不能调整教学班名单：" + semester.getSemesterCode());
        }
    }

    private void requireCapacity(TeachingClass teachingClass, int adding) {
        Integer capacity = teachingClass.getCapacity();
        if (capacity == null) {
            return;
        }
        long current = enrollmentMapper.countByClass(teachingClass.getId());
        if (current + adding > capacity) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                    "教学班容量不足：上限 " + capacity + "，当前 " + current + "，本次添加 " + adding);
        }
    }

    private EnrollmentStudentView toView(EnrollmentStudent student) {
        return new EnrollmentStudentView(student.getEnrollmentId(), student.getStudentId(),
                student.getStudentNo(), student.getStudentName(), student.getJoinedAt());
    }

    private String summarize(List<String> ids) {
        if (ids.size() <= 5) {
            return String.join(", ", ids);
        }
        return String.join(", ", ids.subList(0, 5)) + " 等 " + ids.size() + " 项";
    }

    private String actorId(Actor actor) {
        return actor == null ? null : actor.accountId();
    }
}
