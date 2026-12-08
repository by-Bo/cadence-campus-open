package com.campus.modules.analytics.model;

import java.time.LocalDateTime;

/** Read-only AI answer feedback fact (owned by module AI). */
public class AiFeedbackRow {
    public String id;
    public String qaId;
    public String rating;
    public LocalDateTime createdAt;
}
