package com.campus.modules.academic.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import com.campus.common.util.Ids;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.academic.dto.CalendarOverrideRequest;
import com.campus.modules.academic.dto.CalendarOverrideView;
import com.campus.modules.academic.mapper.CalendarOverrideMapper;
import com.campus.modules.academic.model.CalendarOverride;
import com.campus.modules.academic.model.Semester;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 校历管理（A07）：停课（HOLIDAY）与补课/调休（MAKEUP）。
 *
 * <p>规则：日期必须落在学期内；类型只有两种；同一学期同一日期只能配置一条；
 * MAKEUP 必须指定 replacementDate（按哪一天的教学安排上课），HOLIDAY 不允许填写；
 * 同一学期内同一个 replacementDate 不能被两条调休重复占用。</p>
 */
@Service
public class CalendarService {

    public static final String HOLIDAY = "HOLIDAY";
    public static final String MAKEUP = "MAKEUP";

    private final CalendarOverrideMapper overrideMapper;
    private final SemesterService semesterService;

    public CalendarService(CalendarOverrideMapper overrideMapper, SemesterService semesterService) {
        this.overrideMapper = overrideMapper;
        this.semesterService = semesterService;
    }

    @Transactional(readOnly = true)
    public List<CalendarOverrideView> list(String semesterId) {
        semesterService.require(semesterId);
        return overrideMapper.selectBySemester(semesterId).stream().map(this::toView).toList();
    }

    @Transactional(rollbackFor = Exception.class)
    public CalendarOverrideView create(String semesterId, CalendarOverrideRequest request, Actor actor) {
        Semester semester = semesterService.require(semesterId);
        validate(request, semester, null);

        CalendarOverride override = new CalendarOverride();
        override.setId(Ids.next());
        override.setSemesterId(semesterId);
        apply(override, request);
        override.setCreatedBy(actorId(actor));
        override.setUpdatedBy(actorId(actor));
        if (overrideMapper.insert(override) != 1) {
            throw new BizException(ErrorCode.SYS_INTERNAL, "校历调整写入失败");
        }
        return toView(override);
    }

    @Transactional(rollbackFor = Exception.class)
    public CalendarOverrideView update(String semesterId, String overrideId,
                                       CalendarOverrideRequest request, Actor actor) {
        Semester semester = semesterService.require(semesterId);
        CalendarOverride override = requireOverride(semesterId, overrideId);
        validate(request, semester, overrideId);

        apply(override, request);
        override.setUpdatedBy(actorId(actor));
        if (overrideMapper.update(override) != 1) {
            throw new BizException(ErrorCode.SYS_INTERNAL, "校历调整更新失败");
        }
        return toView(override);
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(String semesterId, String overrideId, Actor actor) {
        semesterService.require(semesterId);
        requireOverride(semesterId, overrideId);
        if (overrideMapper.deleteById(overrideId) != 1) {
            throw new BizException(ErrorCode.SYS_INTERNAL, "校历调整删除失败");
        }
    }

    private void validate(CalendarOverrideRequest request, Semester semester, String excludeId) {
        String type = normalizeType(request.overrideType());
        LocalDate bizDate = request.bizDate();
        requireInSemester(bizDate, semester, "调整日期");

        LocalDate replacementDate = request.replacementDate();
        if (HOLIDAY.equals(type)) {
            if (replacementDate != null) {
                throw new BizException(ErrorCode.PARAM_INVALID, "停课（HOLIDAY）不允许填写补课日期");
            }
        } else {
            if (replacementDate == null) {
                throw new BizException(ErrorCode.PARAM_INVALID, "补课/调休（MAKEUP）必须填写补课日期");
            }
            requireInSemester(replacementDate, semester, "补课日期");
            if (replacementDate.equals(bizDate)) {
                throw new BizException(ErrorCode.PARAM_INVALID, "补课日期不能与调整日期相同");
            }
            if (overrideMapper.countByReplacementDate(semester.getId(), replacementDate, excludeId) > 0) {
                throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                        "该学期的补课日期 " + replacementDate + " 已被其它调休占用");
            }
        }

        if (overrideMapper.countByBizDate(semester.getId(), bizDate, excludeId) > 0) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                    "该学期在 " + bizDate + " 已有校历调整配置");
        }
    }

    private void apply(CalendarOverride override, CalendarOverrideRequest request) {
        override.setBizDate(request.bizDate());
        override.setOverrideType(normalizeType(request.overrideType()));
        override.setReplacementDate(request.replacementDate());
        override.setReason(request.reason() == null ? null : request.reason().trim());
    }

    private CalendarOverride requireOverride(String semesterId, String overrideId) {
        CalendarOverride override = overrideId == null ? null : overrideMapper.selectById(overrideId);
        if (override == null || !semesterId.equals(override.getSemesterId())) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND, "校历调整不存在：" + overrideId);
        }
        return override;
    }

    private String normalizeType(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "调整类型不能为空");
        }
        String type = raw.trim().toUpperCase(Locale.ROOT);
        if (!HOLIDAY.equals(type) && !MAKEUP.equals(type)) {
            throw new BizException(ErrorCode.PARAM_INVALID,
                    "调整类型只能是 HOLIDAY 或 MAKEUP：" + raw);
        }
        return type;
    }

    private void requireInSemester(LocalDate date, Semester semester, String label) {
        if (date.isBefore(semester.getStartDate()) || date.isAfter(semester.getEndDate())) {
            throw new BizException(ErrorCode.PARAM_INVALID,
                    label + " " + date + " 不在学期 " + semester.getStartDate()
                            + " ~ " + semester.getEndDate() + " 范围内");
        }
    }

    private CalendarOverrideView toView(CalendarOverride override) {
        return new CalendarOverrideView(override.getId(), override.getBizDate(),
                override.getOverrideType(), override.getReplacementDate(), override.getReason());
    }

    private String actorId(Actor actor) {
        return actor == null ? null : actor.accountId();
    }
}
