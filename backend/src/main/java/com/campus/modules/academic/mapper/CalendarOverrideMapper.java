package com.campus.modules.academic.mapper;

import com.campus.modules.academic.model.CalendarOverride;
import java.time.LocalDate;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 校历调整持久化（表 acad_calendar_override）。
 */
@Mapper
public interface CalendarOverrideMapper {

    List<CalendarOverride> selectBySemester(@Param("semesterId") String semesterId);

    CalendarOverride selectById(@Param("id") String id);

    long countByBizDate(@Param("semesterId") String semesterId,
                        @Param("bizDate") LocalDate bizDate,
                        @Param("excludeId") String excludeId);

    long countByReplacementDate(@Param("semesterId") String semesterId,
                                @Param("replacementDate") LocalDate replacementDate,
                                @Param("excludeId") String excludeId);

    int insert(CalendarOverride override);

    int update(CalendarOverride override);

    int deleteById(@Param("id") String id);
}
