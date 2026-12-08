package com.campus.modules.academic.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 学生端"我的成绩"联表行：发布版本 + 教学班 + 课程 + 分项 + 分值（一行 = 一个分项）。
 */
public class MyScoreRow {

    private String releaseId;
    private int releaseVersion;
    private String semesterId;
    private String semesterName;
    private LocalDateTime publishedAt;
    private String teachingClassId;
    private String classCode;
    private String courseId;
    private String courseCode;
    private String courseName;
    private String teacherName;
    private String scoreItemId;
    private String itemCode;
    private String itemName;
    private BigDecimal weight;
    private BigDecimal maxScore;
    private BigDecimal score;
    private int sortOrder;

    public String getReleaseId() { return releaseId; }
    public void setReleaseId(String releaseId) { this.releaseId = releaseId; }
    public int getReleaseVersion() { return releaseVersion; }
    public void setReleaseVersion(int releaseVersion) { this.releaseVersion = releaseVersion; }
    public String getSemesterId() { return semesterId; }
    public void setSemesterId(String semesterId) { this.semesterId = semesterId; }
    public String getSemesterName() { return semesterName; }
    public void setSemesterName(String semesterName) { this.semesterName = semesterName; }
    public LocalDateTime getPublishedAt() { return publishedAt; }
    public void setPublishedAt(LocalDateTime publishedAt) { this.publishedAt = publishedAt; }
    public String getTeachingClassId() { return teachingClassId; }
    public void setTeachingClassId(String teachingClassId) { this.teachingClassId = teachingClassId; }
    public String getClassCode() { return classCode; }
    public void setClassCode(String classCode) { this.classCode = classCode; }
    public String getCourseId() { return courseId; }
    public void setCourseId(String courseId) { this.courseId = courseId; }
    public String getCourseCode() { return courseCode; }
    public void setCourseCode(String courseCode) { this.courseCode = courseCode; }
    public String getCourseName() { return courseName; }
    public void setCourseName(String courseName) { this.courseName = courseName; }
    public String getTeacherName() { return teacherName; }
    public void setTeacherName(String teacherName) { this.teacherName = teacherName; }
    public String getScoreItemId() { return scoreItemId; }
    public void setScoreItemId(String scoreItemId) { this.scoreItemId = scoreItemId; }
    public String getItemCode() { return itemCode; }
    public void setItemCode(String itemCode) { this.itemCode = itemCode; }
    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }
    public BigDecimal getWeight() { return weight; }
    public void setWeight(BigDecimal weight) { this.weight = weight; }
    public BigDecimal getMaxScore() { return maxScore; }
    public void setMaxScore(BigDecimal maxScore) { this.maxScore = maxScore; }
    public BigDecimal getScore() { return score; }
    public void setScore(BigDecimal score) { this.score = score; }
    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
}
