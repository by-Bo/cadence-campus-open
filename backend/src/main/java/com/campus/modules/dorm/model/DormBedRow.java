package com.campus.modules.dorm.model;

import java.time.LocalDateTime;

/** Row of dorm_bed plus the active occupant, when any. */
public class DormBedRow {
    public String id;
    public String spaceId;
    public String bedCode;
    public Boolean enabled;
    public LocalDateTime createdAt;
    public String activeStayId;
    public String activeStudentId;
    public String activeStudentName;
    public LocalDateTime occupiedSince;
}
