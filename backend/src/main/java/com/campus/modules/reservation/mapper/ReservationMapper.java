package com.campus.modules.reservation.mapper;

import com.campus.modules.reservation.model.ReservationActionRecord;
import com.campus.modules.reservation.model.ReservationRecord;
import com.campus.modules.reservation.service.ReservationReadService.OccupancyFact;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ReservationMapper {
    int insert(@Param("reservation") ReservationRecord reservation,
               @Param("actorId") String actorId);

    ReservationRecord findById(@Param("id") String id);

    ReservationRecord findByIdForUpdate(@Param("id") String id);

    ReservationRecord findByCode(@Param("fullCode") String fullCode,
                                 @Param("shortCode") String shortCode);

    List<ReservationRecord> findOwn(@Param("accountId") String accountId,
                                    @Param("date") LocalDate date,
                                    @Param("offset") long offset,
                                    @Param("size") int size);

    long countOwn(@Param("accountId") String accountId,
                  @Param("date") LocalDate date);

    List<ReservationRecord> findAdmin(@Param("date") LocalDate date,
                                      @Param("spaceId") String spaceId,
                                      @Param("status") String status,
                                      @Param("scopeBuildings") List<String> scopeBuildings,
                                      @Param("offset") long offset,
                                      @Param("size") int size);

    long countAdmin(@Param("date") LocalDate date,
                    @Param("spaceId") String spaceId,
                    @Param("status") String status,
                    @Param("scopeBuildings") List<String> scopeBuildings);

    int updateStatus(@Param("id") String id,
                     @Param("expectedStatus") String expectedStatus,
                     @Param("newStatus") String newStatus,
                     @Param("expectedVersion") int expectedVersion,
                     @Param("checkedAt") LocalDateTime checkedAt,
                     @Param("actorId") String actorId);

    int insertAction(@Param("action") ReservationActionRecord action,
                     @Param("reservationId") String reservationId,
                     @Param("actorId") String actorId);

    int insertCheckIn(@Param("id") String id,
                      @Param("reservationId") String reservationId,
                      @Param("operatorId") String operatorId,
                      @Param("checkedAt") LocalDateTime checkedAt,
                      @Param("mode") String mode,
                      @Param("reason") String reason);

    List<ReservationActionRecord> findActions(@Param("reservationId") String reservationId);

    List<ReservationRecord> findDuePending(@Param("now") LocalDateTime now);

    List<ReservationRecord> findDueNoShow(@Param("date") LocalDate date,
                                          @Param("minute") int minute,
                                          @Param("graceMinutes") int graceMinutes);

    List<ReservationRecord> findDueCompleted(@Param("date") LocalDate date,
                                             @Param("minute") int minute);

    List<OccupancyFact> findOccupancyFacts(@Param("from") LocalDate from,
                                           @Param("through") LocalDate through,
                                           @Param("scopeBuildings") List<String> scopeBuildings);
}
