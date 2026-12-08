package com.campus.modules.reservation.dto;

import java.util.List;

public record ResourceAdminView(
        String id,
        String roomId,
        String number,
        String name,
        String location,
        int capacity,
        List<String> equipment,
        boolean enabled,
        boolean autoApprove,
        Integer open,
        Integer close) {
}
