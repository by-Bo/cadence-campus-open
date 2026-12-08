package com.campus.modules.analytics.model;

import java.time.LocalDateTime;

/** Fault cluster (same space + category) used by the alert endpoint. */
public class FaultClusterRow {
    public String spaceId;
    public String spaceCode;
    public String spaceName;
    public String categoryCode;
    public Long orderCount;
    public LocalDateTime firstAt;
    public LocalDateTime lastAt;
}
