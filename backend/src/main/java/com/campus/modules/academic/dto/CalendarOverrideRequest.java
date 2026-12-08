package com.campus.modules.academic.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * 新增或修改校历调整。overrideType 只接受 HOLIDAY / MAKEUP（大小写不敏感）。
 */
public record CalendarOverrideRequest(@NotNull LocalDate bizDate,
                                      @NotNull String overrideType,
                                      LocalDate replacementDate,
                                      @Size(max = 255) String reason) {
}
