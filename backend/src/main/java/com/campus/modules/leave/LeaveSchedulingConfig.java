package com.campus.modules.leave;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Enables the leave reminder job; safe to keep when other modules add their own scheduled work. */
@Configuration
@EnableScheduling
public class LeaveSchedulingConfig {
}
