package com.campus.modules.feedback.model;

import java.time.LocalDateTime;

/** Row of fb_ticket joined with submitter / assignee names. */
public class FbTicketRow {
    public String id;
    public String submitterId;
    public String assigneeId;
    public String categoryCode;
    public String description;
    public String status;
    public Integer version;
    public Integer rating;
    public String ratingComment;
    public LocalDateTime ratedAt;
    public LocalDateTime closedAt;
    public LocalDateTime createdAt;
    public LocalDateTime updatedAt;
    public String submitterName;
    public String assigneeName;
}
