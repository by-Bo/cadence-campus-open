package com.campus.modules.portal.dto;

import java.time.LocalDate;
import java.util.List;
import com.campus.modules.reservation.dto.ReceiptView;

public record HomeView(LocalDate date, int now, int week, String name, String semesterId,
                       List<Event> schedule, List<ReceiptView> receipts) {
    public record Event(String id, String title, String location, int start, int end,
                        String type, String teachingClassId) {}
}
