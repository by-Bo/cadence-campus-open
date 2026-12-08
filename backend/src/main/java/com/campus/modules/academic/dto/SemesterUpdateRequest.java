package com.campus.modules.academic.dto;

import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * 修改学期。学期编码创建后不可修改，因此本请求不含编码字段。
 */
public record SemesterUpdateRequest(@Size(max = 128) String name,
                                    LocalDate startDate,
                                    LocalDate endDate,
                                    Boolean enabled) {
}
