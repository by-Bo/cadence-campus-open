package com.campus.modules.attendance.model;

import java.time.LocalDateTime;

/**
 * 人工更正审计联表行（含操作人姓名），仅用于展示。
 */
public class AttendanceCorrectionRow {

    private String id;
    private String recordId;
    private String oldStatus;
    private String newStatus;
    private LocalDateTime oldCheckedAt;
    private LocalDateTime newCheckedAt;
    private String reason;
    private String operatorId;
    private String operatorName;
    private LocalDateTime createdAt;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getRecordId() {
        return recordId;
    }

    public void setRecordId(String recordId) {
        this.recordId = recordId;
    }

    public String getOldStatus() {
        return oldStatus;
    }

    public void setOldStatus(String oldStatus) {
        this.oldStatus = oldStatus;
    }

    public String getNewStatus() {
        return newStatus;
    }

    public void setNewStatus(String newStatus) {
        this.newStatus = newStatus;
    }

    public LocalDateTime getOldCheckedAt() {
        return oldCheckedAt;
    }

    public void setOldCheckedAt(LocalDateTime oldCheckedAt) {
        this.oldCheckedAt = oldCheckedAt;
    }

    public LocalDateTime getNewCheckedAt() {
        return newCheckedAt;
    }

    public void setNewCheckedAt(LocalDateTime newCheckedAt) {
        this.newCheckedAt = newCheckedAt;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public String getOperatorId() {
        return operatorId;
    }

    public void setOperatorId(String operatorId) {
        this.operatorId = operatorId;
    }

    public String getOperatorName() {
        return operatorName;
    }

    public void setOperatorName(String operatorName) {
        this.operatorName = operatorName;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
