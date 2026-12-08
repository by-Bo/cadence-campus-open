package com.campus.modules.analytics.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Read-only reservation fact used by occupancy and check-in metrics. */
public class ReservationFactRow {
    public String id;
    public String spaceId;
    public String spaceCode;
    public String spaceName;
    public LocalDate bizDate;
    public Integer startMinute;
    public Integer endMinute;
    public String status;
    public LocalDateTime checkedAt;
    public LocalDateTime createdAt;
    public String accountId;
}
