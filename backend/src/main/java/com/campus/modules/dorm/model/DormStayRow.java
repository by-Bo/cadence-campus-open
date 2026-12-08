package com.campus.modules.dorm.model;

import java.time.LocalDateTime;

/** Row of dorm_stay_record joined with bed / room / student labels. */
public class DormStayRow {
    public String id;
    public String bedId;
    public String studentId;
    public LocalDateTime startsAt;
    public LocalDateTime endsAt;
    public String changeReason;
    public String stayType;
    public LocalDateTime createdAt;
    public String bedCode;
    public String spaceId;
    public String roomCode;
    public String roomName;
    public String buildingCode;
    public Integer floorNo;
    public String studentName;
}
