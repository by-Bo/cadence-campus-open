package com.campus.modules.academic.model;

import java.time.LocalDateTime;

/**
 * 成绩发布版本（表 acad_score_release）。
 *
 * <p>本模块用 DRAFT 承载"录入中的成绩"，发布即置为 PUBLISHED；由于
 * {@code acad_score_record.release_id} 为 NOT NULL，录入前必须先有 DRAFT 版本。</p>
 */
public class ScoreRelease {

    public static final String STATUS_DRAFT = "DRAFT";
    public static final String STATUS_PUBLISHED = "PUBLISHED";

    private String id;
    private String teachingClassId;
    private int releaseVersion;
    private String status;
    private LocalDateTime publishedAt;
    private String createdBy;
    private LocalDateTime createdAt;
    private String updatedBy;
    private LocalDateTime updatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTeachingClassId() { return teachingClassId; }
    public void setTeachingClassId(String teachingClassId) { this.teachingClassId = teachingClassId; }
    public int getReleaseVersion() { return releaseVersion; }
    public void setReleaseVersion(int releaseVersion) { this.releaseVersion = releaseVersion; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getPublishedAt() { return publishedAt; }
    public void setPublishedAt(LocalDateTime publishedAt) { this.publishedAt = publishedAt; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public String getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(String updatedBy) { this.updatedBy = updatedBy; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public boolean isPublished() { return STATUS_PUBLISHED.equals(status); }
    public boolean isDraft() { return STATUS_DRAFT.equals(status); }
}
