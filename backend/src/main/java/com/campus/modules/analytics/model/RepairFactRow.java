package com.campus.modules.analytics.model;

import java.time.LocalDateTime;

/** Read-only repair fact (owned by module D). */
public class RepairFactRow {
    public String id;
    public String spaceId;
    public String spaceCode;
    public String spaceName;
    public String categoryCode;
    public String status;
    public LocalDateTime createdAt;
    public LocalDateTime acceptedAt;
    public LocalDateTime completedAt;
}
