package com.campus.modules.reservation.mapper;

import com.campus.modules.reservation.model.OccupiedConflictRecord;
import com.campus.modules.reservation.model.OccupiedSlotRecord;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface OccupiedSlotMapper {
    List<String> lockSpaceRows(@Param("spaceIds") List<String> spaceIds);

    List<OccupiedConflictRecord> findConflicts(@Param("spaceId") String spaceId,
                                               @Param("date") LocalDate date,
                                               @Param("slots") List<Integer> slots);

    List<OccupiedSlotRecord> findByDate(@Param("spaceId") String spaceId,
                                        @Param("date") LocalDate date);

    List<OccupiedSlotRecord> findSource(@Param("sourceType") String sourceType,
                                        @Param("sourceId") String sourceId);

    int insertSlot(@Param("id") String id,
                   @Param("spaceId") String spaceId,
                   @Param("date") LocalDate date,
                   @Param("slotStart") int slotStart,
                   @Param("sourceType") String sourceType,
                   @Param("sourceId") String sourceId,
                   @Param("reservationId") String reservationId,
                   @Param("classSessionId") String classSessionId,
                   @Param("actorId") String actorId);

    int deleteBySource(@Param("sourceType") String sourceType,
                       @Param("sourceId") String sourceId);

    int insertEvent(@Param("id") String id,
                    @Param("spaceId") String spaceId,
                    @Param("date") LocalDate date,
                    @Param("slotStart") int slotStart,
                    @Param("sourceType") String sourceType,
                    @Param("sourceId") String sourceId,
                    @Param("actionCode") String actionCode,
                    @Param("eventAt") LocalDateTime eventAt,
                    @Param("actorId") String actorId);
}
