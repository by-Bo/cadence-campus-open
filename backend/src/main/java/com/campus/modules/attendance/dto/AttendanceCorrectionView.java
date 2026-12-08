package com.campus.modules.attendance.dto;

import java.time.LocalDateTime;

/**
 * 人工更正历史（按时间正序）。
 */
public record AttendanceCorrectionView(String id,
                                       String recordId,
                                       String oldStatus,
                                       String newStatus,
                                       LocalDateTime oldCheckedAt,
                                       LocalDateTime newCheckedAt,
                                       String reason,
                                       String operatorId,
                                       String operatorName,
                                       LocalDateTime createdAt) {
}
