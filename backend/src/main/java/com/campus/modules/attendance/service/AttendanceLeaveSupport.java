package com.campus.modules.attendance.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.leave.service.LeaveReadService;
import com.campus.modules.leave.service.LeaveReadService.ApprovedLeave;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/**
 * 已批准请假的只读集成。
 *
 * <p>成员 5 的 {@link LeaveReadService} 目前只有接口、没有实现，因此用
 * {@link ObjectProvider} 可选注入：</p>
 * <ul>
 *   <li>未实现时：任务照常创建、签到照常可用，只是不产生 LEAVE，也不伪造请假数据；</li>
 *   <li>已实现时：只有 APPROVED 且与"课次实际上课区间"重叠的请假才生效；</li>
 *   <li>创建/关闭任务时查询失败按"无请假"降级并记录日志，避免请假服务拖垮核心考勤；</li>
 *   <li>教师人工更正为 LEAVE 时必须能核验请假事实，核验不可用则拒绝，不猜测。</li>
 * </ul>
 */
@Component
public class AttendanceLeaveSupport {

    private static final Logger LOG = LoggerFactory.getLogger(AttendanceLeaveSupport.class);

    private final ObjectProvider<LeaveReadService> leaveReadServices;

    public AttendanceLeaveSupport(ObjectProvider<LeaveReadService> leaveReadServices) {
        this.leaveReadServices = leaveReadServices;
    }

    /** 请假只读服务是否已由成员 5 交付。 */
    public boolean available() {
        return leaveReadServices.getIfAvailable() != null;
    }

    /**
     * 查询与 [from, until) 重叠的已批准请假；服务缺失或查询失败时返回空（不伪造请假）。
     *
     * @return 最早开始的那条请假
     */
    public Optional<ApprovedLeave> overlap(String studentId, LocalDateTime from,
                                           LocalDateTime until, Actor actor) {
        LeaveReadService service = leaveReadServices.getIfAvailable();
        if (service == null || studentId == null || from == null || until == null) {
            return Optional.empty();
        }
        try {
            return firstOverlapping(service.approved(studentId, from, until, actor), from, until);
        } catch (RuntimeException failure) {
            LOG.warn("请假只读查询失败，考勤按无请假处理：student={}, error={}",
                    studentId, failure.getClass().getSimpleName());
            return Optional.empty();
        }
    }

    /**
     * 人工更正为 LEAVE 时使用：必须拿到真实、已批准且与课次重叠的请假。
     * 服务未实现返回 503；核验不到返回 409；不伪造请假。
     */
    public ApprovedLeave requireOverlap(String studentId, LocalDateTime from,
                                        LocalDateTime until, Actor actor) {
        LeaveReadService service = leaveReadServices.getIfAvailable();
        if (service == null) {
            throw new BizException(ErrorCode.SYS_UNAVAILABLE_DEPENDENCY,
                    "请假服务尚未就绪，无法核验已批准请假");
        }
        List<ApprovedLeave> leaves;
        try {
            leaves = service.approved(studentId, from, until, actor);
        } catch (BizException failure) {
            throw failure;
        } catch (RuntimeException failure) {
            LOG.warn("请假只读查询失败，拒绝更正为 LEAVE：student={}, error={}",
                    studentId, failure.getClass().getSimpleName());
            throw new BizException(ErrorCode.SYS_UNAVAILABLE_DEPENDENCY,
                    "请假服务暂不可用，无法核验已批准请假");
        }
        return firstOverlapping(leaves, from, until)
                .orElseThrow(() -> new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                        "没有与本次课次时间重叠的已批准请假，不能标记为请假"));
    }

    private Optional<ApprovedLeave> firstOverlapping(List<ApprovedLeave> leaves,
                                                     LocalDateTime from, LocalDateTime until) {
        if (leaves == null || leaves.isEmpty()) {
            return Optional.empty();
        }
        return leaves.stream()
                .filter(Objects::nonNull)
                .filter(leave -> leave.id() != null && leave.startsAt() != null && leave.endsAt() != null)
                .filter(leave -> AttendanceTimes.overlaps(leave.startsAt(), leave.endsAt(), from, until))
                .min(Comparator.comparing(ApprovedLeave::startsAt));
    }
}
