package com.campus.modules.academic.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import com.campus.common.util.Ids;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.academic.dto.PeriodRequest;
import com.campus.modules.academic.dto.PeriodView;
import com.campus.modules.academic.mapper.AcademicPeriodMapper;
import com.campus.modules.academic.model.AcademicPeriod;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 节次管理（A07）。
 *
 * <p>节次描述"第几节是几点到几点"。课次目前以分钟偏移落库、并未记录 period_id，
 * 因此删除节次时只能按"该学期是否已有课次"做保守判定，宁可不删也不误删。</p>
 */
@Service
public class AcademicPeriodService {

    private final AcademicPeriodMapper periodMapper;
    private final SemesterService semesterService;

    public AcademicPeriodService(AcademicPeriodMapper periodMapper, SemesterService semesterService) {
        this.periodMapper = periodMapper;
        this.semesterService = semesterService;
    }

    @Transactional(readOnly = true)
    public List<PeriodView> list(String semesterId) {
        semesterService.require(semesterId);
        return periodMapper.selectBySemester(semesterId).stream().map(this::toView).toList();
    }

    @Transactional(rollbackFor = Exception.class)
    public PeriodView create(String semesterId, PeriodRequest request, Actor actor) {
        semesterService.require(semesterId);
        requireTimeOrder(request);
        String name = resolveName(request);
        if (periodMapper.countByPeriodNo(semesterId, request.periodNo(), null) > 0) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                    "该学期已存在节次编号 " + request.periodNo());
        }

        AcademicPeriod period = new AcademicPeriod();
        period.setId(Ids.next());
        period.setSemesterId(semesterId);
        period.setPeriodNo(request.periodNo());
        period.setName(name);
        period.setStartTime(request.startTime());
        period.setEndTime(request.endTime());
        period.setCreatedBy(actorId(actor));
        period.setUpdatedBy(actorId(actor));
        if (periodMapper.insert(period) != 1) {
            throw new BizException(ErrorCode.SYS_INTERNAL, "节次写入失败");
        }
        return toView(period);
    }

    @Transactional(rollbackFor = Exception.class)
    public PeriodView update(String semesterId, String periodId, PeriodRequest request, Actor actor) {
        semesterService.require(semesterId);
        AcademicPeriod period = requirePeriod(semesterId, periodId);
        requireTimeOrder(request);
        String name = resolveName(request);
        if (periodMapper.countByPeriodNo(semesterId, request.periodNo(), periodId) > 0) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                    "该学期已存在节次编号 " + request.periodNo());
        }

        period.setPeriodNo(request.periodNo());
        period.setName(name);
        period.setStartTime(request.startTime());
        period.setEndTime(request.endTime());
        period.setUpdatedBy(actorId(actor));
        if (periodMapper.update(period) != 1) {
            throw new BizException(ErrorCode.SYS_INTERNAL, "节次更新失败");
        }
        return toView(period);
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(String semesterId, String periodId, Actor actor) {
        semesterService.require(semesterId);
        requirePeriod(semesterId, periodId);
        long sessions = periodMapper.countClassSessionsOfSemester(semesterId);
        if (sessions > 0) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                    "该学期已有 " + sessions + " 条课次；课次未记录节次引用，无法精确判定，"
                            + "为避免误删，节次暂不允许删除");
        }
        if (periodMapper.deleteById(periodId) != 1) {
            throw new BizException(ErrorCode.SYS_INTERNAL, "节次删除失败");
        }
    }

    private AcademicPeriod requirePeriod(String semesterId, String periodId) {
        AcademicPeriod period = periodId == null ? null : periodMapper.selectById(periodId);
        if (period == null || !semesterId.equals(period.getSemesterId())) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND, "节次不存在：" + periodId);
        }
        return period;
    }

    private void requireTimeOrder(PeriodRequest request) {
        if (!request.startTime().isBefore(request.endTime())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "节次开始时间必须早于结束时间");
        }
    }

    private String resolveName(PeriodRequest request) {
        if (request.name() != null && !request.name().isBlank()) {
            return request.name().trim();
        }
        return "第 " + request.periodNo() + " 节";
    }

    private PeriodView toView(AcademicPeriod period) {
        return new PeriodView(period.getId(), period.getPeriodNo(), period.getName(),
                period.getStartTime(), period.getEndTime());
    }

    private String actorId(Actor actor) {
        return actor == null ? null : actor.accountId();
    }
}
