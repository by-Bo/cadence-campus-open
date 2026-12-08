package com.campus.modules.reservation.dto;
import java.time.LocalDate;
import java.util.List;
public record AvailabilityView(RoomView room, LocalDate date, List<Segment> segments) {
    public record Segment(int start, int end, String kind) {}
}
