package com.campus.modules.reservation.service;
import java.time.LocalDate;
import java.util.List;
import com.campus.common.util.TimeSlots;
import com.campus.framework.security.AuthContext.Actor;
public interface OccupancyService {
    // Every mutating operation joins the caller's transaction and revalidates authorization.
    Preview preview(List<Interval> intervals, Actor actor);
    void lock(List<SpaceDay> days);
    void acquire(List<Interval> intervals, String sourceType, String sourceId, Actor actor);
    void release(String sourceType, String sourceId, Actor actor);
    record SpaceDay(String spaceId, LocalDate date) {}
    record Interval(String spaceId, TimeSlots.Window window) {}
    record Conflict(String sourceType, String sourceId, String spaceId, TimeSlots.Window window) {}
    record Preview(List<Conflict> conflicts, String previewToken) {}
}
