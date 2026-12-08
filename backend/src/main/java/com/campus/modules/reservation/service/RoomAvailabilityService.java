package com.campus.modules.reservation.service;
import java.time.LocalDate;
import java.util.List;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.reservation.dto.*;
public interface RoomAvailabilityService {
    AvailabilityView availability(String roomId, LocalDate date, Actor actor);
    SearchResult search(AvailabilityQuery query, Actor actor);
    record SearchResult(List<AvailabilityView> rooms, long queriedAt) {}
}
