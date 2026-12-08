package com.campus.modules.academic.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * 已发布成绩的更正请求：reason 必填。
 */
public record CorrectionRequest(@Size(max = 64) String scoreItemId,
                                @NotNull BigDecimal newScore,
                                @Size(max = 500) String reason) {
}
