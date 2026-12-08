package com.campus.modules.academic.dto;

import java.util.List;

/**
 * 冲突预检查结果：{@code valid=false} 时 {@code conflicts} 给出全部冲突明细。
 */
public record ScheduleConflictCheckResult(boolean valid, int conflictCount,
                                          List<ScheduleConflictView> conflicts) {
}
