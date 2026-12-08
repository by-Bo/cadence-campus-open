package com.campus.modules.reservation.service;
import java.time.LocalDate;
import java.util.List;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.reservation.dto.ReceiptView;
public interface ReservationReadService {
    List<ReceiptView> ownReservations(LocalDate date, Actor actor);
    List<OccupancyFact> occupancyFacts(LocalDate from, LocalDate through, Actor actor);
    record OccupancyFact(String spaceId, LocalDate date, int slotStart, String sourceType,
                         String sourceId, String status, boolean checkedIn, long occurredAt) {}
}
