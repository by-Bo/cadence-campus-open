package com.campus.modules.academic.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 成绩更正审计（表 acad_score_correction）：记录某条成绩被改动的旧值、新值与原因。
 */
public class ScoreCorrection {

    private String id;
    private String scoreRecordId;
    private BigDecimal oldScore;
    private BigDecimal newScore;
    private String reason;
    private String createdBy;
    private LocalDateTime createdAt;
    private String updatedBy;
    private LocalDateTime updatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getScoreRecordId() { return scoreRecordId; }
    public void setScoreRecordId(String scoreRecordId) { this.scoreRecordId = scoreRecordId; }
    public BigDecimal getOldScore() { return oldScore; }
    public void setOldScore(BigDecimal oldScore) { this.oldScore = oldScore; }
    public BigDecimal getNewScore() { return newScore; }
    public void setNewScore(BigDecimal newScore) { this.newScore = newScore; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public String getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(String updatedBy) { this.updatedBy = updatedBy; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
