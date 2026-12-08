package com.campus.modules.leave.model;

import java.time.LocalDateTime;

/** Row of leave_request plus read-only join columns used by list/detail queries. */
public class LeaveRequestRow {
    public String id;
    public String studentId;
    public String approverId;
    public LocalDateTime startsAt;
    public LocalDateTime endsAt;
    public String reason;
    public String status;
    public Integer version;
    public LocalDateTime createdAt;
    public LocalDateTime updatedAt;
    public String studentName;
    public String approverName;
    public String className;
    public Integer attachmentCount;
}
