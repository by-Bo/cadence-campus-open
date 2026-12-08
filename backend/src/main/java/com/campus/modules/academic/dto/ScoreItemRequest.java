package com.campus.modules.academic.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * 新增/修改成绩分项。itemCode 可选：为空时按分项名派生；maxScore 默认 100。
 */
public record ScoreItemRequest(@Size(max = 64) String itemCode,
                               @Size(max = 128) String itemName,
                               @NotNull BigDecimal weight,
                               BigDecimal maxScore,
                               Integer sortOrder) {
}
