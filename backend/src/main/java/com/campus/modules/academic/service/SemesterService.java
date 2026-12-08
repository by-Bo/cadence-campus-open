package com.campus.modules.academic.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.exception.BizException;
import com.campus.common.util.Ids;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.academic.dto.SemesterCreateRequest;
import com.campus.modules.academic.dto.SemesterUpdateRequest;
import com.campus.modules.academic.dto.SemesterView;
import com.campus.modules.academic.mapper.SemesterMapper;
import com.campus.modules.academic.model.Semester;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 学期管理（A07）。
 *
 * <p>规则：学期编码唯一且创建后不可修改；开始日期必须为星期一；结束日期不早于开始日期；
 * 教学周次由起止日期推导，不落库。</p>
 */
@Service
public class SemesterService {

    /** 学期编码：大写字母/数字开头，允许大写字母、数字、点、下划线、连字符。 */
    private static final Pattern CODE_PATTERN = Pattern.compile("^[A-Z0-9][A-Z0-9._-]{1,63}$");

    private final SemesterMapper semesterMapper;
    private final TeachingWeekCalculator calculator;

    public SemesterService(SemesterMapper semesterMapper, TeachingWeekCalculator calculator) {
        this.semesterMapper = semesterMapper;
        this.calculator = calculator;
    }

    @Transactional(readOnly = true)
    public PageResult<SemesterView> page(String keyword, Boolean enabled, PageQuery query) {
        String normalizedKeyword = keyword == null || keyword.isBlank() ? null : keyword.trim();
        long total = semesterMapper.countPage(normalizedKeyword, enabled);
        List<SemesterView> items = total == 0
                ? List.of()
                : semesterMapper.selectPage(normalizedKeyword, enabled, query.offset(), query.size())
                        .stream()
                        .map(this::toView)
                        .toList();
        return PageResult.of(items, total, query);
    }

    @Transactional(readOnly = true)
    public SemesterView detail(String id) {
        return toView(require(id));
    }

    @Transactional(rollbackFor = Exception.class)
    public SemesterView create(SemesterCreateRequest request, Actor actor) {
        String code = normalizeCode(request.semesterCode());
        String name = requireName(request.name());
        LocalDate startDate = request.startDate();
        LocalDate endDate = request.endDate();
        requireMondayStart(startDate);
        requireDateOrder(startDate, endDate);
        if (semesterMapper.countByCode(code, null) > 0) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "学期编码已存在：" + code);
        }

        Semester semester = new Semester();
        semester.setId(Ids.next());
        semester.setSemesterCode(code);
        semester.setName(name);
        semester.setStartDate(startDate);
        semester.setEndDate(endDate);
        semester.setEnabled(request.enabled() == null || request.enabled());
        semester.setCreatedBy(actorId(actor));
        semester.setUpdatedBy(actorId(actor));
        if (semesterMapper.insert(semester) != 1) {
            throw new BizException(ErrorCode.SYS_INTERNAL, "学期写入失败");
        }
        return toView(semester);
    }

    @Transactional(rollbackFor = Exception.class)
    public SemesterView update(String id, SemesterUpdateRequest request, Actor actor) {
        Semester existing = require(id);
        String name = request.name() == null ? existing.getName() : requireName(request.name());
        LocalDate startDate = request.startDate() == null ? existing.getStartDate() : request.startDate();
        LocalDate endDate = request.endDate() == null ? existing.getEndDate() : request.endDate();
        boolean enabled = request.enabled() == null ? existing.isEnabled() : request.enabled();
        requireMondayStart(startDate);
        requireDateOrder(startDate, endDate);

        existing.setName(name);
        existing.setStartDate(startDate);
        existing.setEndDate(endDate);
        existing.setEnabled(enabled);
        existing.setUpdatedBy(actorId(actor));
        if (semesterMapper.update(existing) != 1) {
            throw new BizException(ErrorCode.SYS_INTERNAL, "学期更新失败");
        }
        return toView(existing);
    }

    /** 供本模块其它服务（节次、校历）校验学期存在性。 */
    @Transactional(readOnly = true)
    public Semester require(String id) {
        Semester semester = id == null ? null : semesterMapper.selectById(id);
        if (semester == null) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND, "学期不存在：" + id);
        }
        return semester;
    }

    /** 按日期查找生效中的学期；若当天未落入任何启用学期，则回退到最近一个启用学期。 */
    @Transactional(readOnly = true)
    public java.util.Optional<Semester> findActiveOnDate(LocalDate date) {
        if (date != null) {
            Semester exact = semesterMapper.selectActiveOnDate(date);
            if (exact != null) return java.util.Optional.of(exact);
        }
        List<Semester> enabled = semesterMapper.selectPage(null, Boolean.TRUE, 0, 1);
        return enabled.isEmpty() ? java.util.Optional.empty() : java.util.Optional.of(enabled.get(0));
    }

    @Transactional(readOnly = true)
    public java.util.Optional<Semester> findByCode(String code) {
        if (code == null || code.isBlank()) return java.util.Optional.empty();
        String norm = code.trim().toUpperCase();
        return semesterMapper.selectPage(norm, null, 0, 20).stream()
                .filter(s -> norm.equalsIgnoreCase(s.getSemesterCode()))
                .findFirst();
    }

    public int weekOf(Semester semester, LocalDate date) {
        if (semester == null || date == null) return 0;
        if (date.isBefore(semester.getStartDate()) || date.isAfter(semester.getEndDate())) return 0;
        return calculator.weekOf(date, semester.getStartDate(), semester.getEndDate());
    }

    private SemesterView toView(Semester semester) {
        return new SemesterView(semester.getId(), semester.getSemesterCode(), semester.getName(),
                semester.getStartDate(), semester.getEndDate(), semester.isEnabled(),
                calculator.totalWeeks(semester.getStartDate(), semester.getEndDate()));
    }

    private String normalizeCode(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "学期编码不能为空");
        }
        String code = raw.trim().toUpperCase();
        if (!CODE_PATTERN.matcher(code).matches()) {
            throw new BizException(ErrorCode.PARAM_INVALID,
                    "学期编码只能包含大写字母、数字与 . _ -，长度 2 至 64：" + code);
        }
        return code;
    }

    private String requireName(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "学期名称不能为空");
        }
        return raw.trim();
    }

    private void requireMondayStart(LocalDate startDate) {
        if (startDate == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "学期开始日期不能为空");
        }
        if (startDate.getDayOfWeek() != DayOfWeek.MONDAY) {
            throw new BizException(ErrorCode.PARAM_INVALID,
                    "学期开始日期必须为星期一：" + startDate);
        }
    }

    private void requireDateOrder(LocalDate startDate, LocalDate endDate) {
        if (endDate == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "学期结束日期不能为空");
        }
        if (endDate.isBefore(startDate)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "学期结束日期不能早于开始日期");
        }
    }

    private String actorId(Actor actor) {
        return actor == null ? null : actor.accountId();
    }
}
