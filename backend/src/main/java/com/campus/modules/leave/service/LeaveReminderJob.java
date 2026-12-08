package com.campus.modules.leave.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Daily leave reminder / expiry sweep, delivered with the leave package. */
@Component
@ConditionalOnProperty(name = "campus.leave.reminder.enabled", havingValue = "true", matchIfMissing = true)
public class LeaveReminderJob {

    private static final Logger LOG = LoggerFactory.getLogger(LeaveReminderJob.class);

    private final LeaveService service;

    public LeaveReminderJob(LeaveService service) { this.service = service; }

    @Scheduled(cron = "${campus.leave.reminder.cron:0 5 8 * * *}", zone = "Asia/Shanghai")
    public void sweep() {
        int processed = service.remindOverdue();
        LOG.info("Leave reminder sweep finished, affected={}", processed);
    }
}
