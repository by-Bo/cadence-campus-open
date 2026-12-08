package com.campus.modules.academic.dto;

import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * 修改单次课次：节次、教室、上课日期（改期）。
 *
 * <p>教学班与学期不可通过本接口修改。字段为 null 表示保持原值。</p>
 */
public record ScheduleUpdateRequest(@Size(max = 64) String periodId,
                                    @Size(max = 64) String roomId,
                                    LocalDate bizDate) {
}
