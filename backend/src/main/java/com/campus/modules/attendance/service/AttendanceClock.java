package com.campus.modules.attendance.service;

import com.campus.common.constant.CampusConstants;
import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/**
 * 考勤业务时钟：统一使用 Asia/Shanghai，签到/迟到/任务状态判断只认服务端时间。
 *
 * <p>默认取系统时钟；测试可注入 {@link Clock} 固定时间，生产不需要额外配置。</p>
 */
@Component
public class AttendanceClock {

    private final ObjectProvider<Clock> clocks;

    public AttendanceClock(ObjectProvider<Clock> clocks) {
        this.clocks = clocks;
    }

    public LocalDateTime now() {
        Clock clock = clocks.getIfAvailable();
        if (clock == null) {
            return LocalDateTime.now(CampusConstants.CAMPUS_ZONE);
        }
        return LocalDateTime.now(clock.withZone(CampusConstants.CAMPUS_ZONE));
    }
}
