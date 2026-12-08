package com.campus.modules.reservation.service;

import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.notify.service.NotificationOutboxService;
import com.campus.modules.notify.service.NotificationOutboxService.Event;
import com.campus.modules.reservation.model.ReservationRecord;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

@Component
public class ReservationNotifications {
    private final ObjectProvider<NotificationOutboxService> outbox;

    public ReservationNotifications(ObjectProvider<NotificationOutboxService> outbox) {
        this.outbox = outbox;
    }

    public void reservationChanged(ReservationRecord reservation, Actor actor,
                                   String template, String targetPath) {
        NotificationOutboxService service = outbox.getIfAvailable();
        if (service == null) {
            return;
        }
        service.append(new Event(
                reservation.id() + ":" + reservation.status() + ":" + template,
                "reservation",
                reservation.id(),
                reservation.accountId(),
                "IN_APP",
                template,
                Map.of("reservationId", reservation.id(), "status", reservation.status()),
                targetPath));
    }
}
