package com.campus.modules.academic.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * 创建学期。{@code enabled} 为空时默认启用。
 */
public record SemesterCreateRequest(@Size(max = 64) String semesterCode,
                                    @Size(max = 128) String name,
                                    @NotNull LocalDate startDate,
                                    @NotNull LocalDate endDate,
                                    Boolean enabled) {
}
