package com.campus.modules.attendance.model;

import java.time.LocalDateTime;

/**
 * 人工更正审计（表 att_correction）：只追加。
 *
 * <p>每次更正保存原状态、新状态、原/新签到时间、原因、操作人；att_record 上的
 * correction_reason 只是"最近一次原因"的冗余展示字段，历史以本表为准。</p>
 */
public class AttendanceCorrection {

    private String id;
    private String recordId;
    private String taskId;
    private String studentId;
    private String oldStatus;
    private String newStatus;
    private LocalDateTime oldCheckedAt;
    private LocalDateTime newCheckedAt;
    private String reason;
    private String operatorId;
    private String createdBy;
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

    public String getTaskId() {
        return taskId;
    }

    public void setTaskId(String taskId) {
        this.taskId = taskId;
    }

    public String getStudentId() {
        return studentId;
    }

    public void setStudentId(String studentId) {
        this.studentId = studentId;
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

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
