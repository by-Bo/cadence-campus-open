package com.campus.modules.leave.model;

import java.time.LocalDateTime;

/** Row of leave_action plus the actor display name. */
public class LeaveActionRow {
    public String id;
    public String leaveId;
    public String actorId;
    public String actionCode;
    public String fromStatus;
    public String toStatus;
    public String reason;
    public LocalDateTime createdAt;
    public String actorName;
}
