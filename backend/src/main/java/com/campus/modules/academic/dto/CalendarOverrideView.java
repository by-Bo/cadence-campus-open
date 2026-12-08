package com.campus.modules.academic.dto;

import java.time.LocalDate;

/**
 * 校历调整视图。
 */
public record CalendarOverrideView(String id, LocalDate bizDate, String overrideType,
                                   LocalDate replacementDate, String reason) {
}
