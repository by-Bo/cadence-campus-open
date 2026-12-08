package com.campus.modules.reservation.service;

import com.campus.modules.system.service.SystemReadService;
import java.util.Optional;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

@Component
public class ReservationSystemSettings {
    public static final String GRACE_PARAM = "reservation.checkin.grace_minutes";
    private final ObjectProvider<SystemReadService> system;

    public ReservationSystemSettings(ObjectProvider<SystemReadService> system) {
        this.system = system;
    }

    public int checkInGraceMinutes() {
        SystemReadService service = system.getIfAvailable();
        if (service == null) {
            return 15;
        }
        Optional<String> configured = service.parameter(GRACE_PARAM);
        if (configured.isEmpty()) {
            return 15;
        }
        try {
            int value = Integer.parseInt(configured.get());
            return value >= 0 && value <= 120 ? value : 15;
        } catch (NumberFormatException ignored) {
            return 15;
        }
    }
}
