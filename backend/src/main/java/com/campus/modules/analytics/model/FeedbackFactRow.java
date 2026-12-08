package com.campus.modules.analytics.model;

import java.time.LocalDateTime;

/** Read-only feedback ticket fact (owned by module E, reused for service-quality metrics). */
public class FeedbackFactRow {
    public String id;
    public String submitterId;
    public String categoryCode;
    public String status;
    public LocalDateTime createdAt;
    public LocalDateTime closedAt;
    public Integer rating;
}
