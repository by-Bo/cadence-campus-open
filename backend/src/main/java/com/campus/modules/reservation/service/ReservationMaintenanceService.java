package com.campus.modules.reservation.service;

import com.campus.common.util.Ids;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.reservation.mapper.ReservationMapper;
import com.campus.modules.reservation.mapper.ResourceMapper;
import com.campus.modules.reservation.model.ResourceRecord;
import com.campus.modules.reservation.model.ReservationActionRecord;
import com.campus.modules.reservation.model.ReservationRecord;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReservationMaintenanceService {
    private static final Logger LOG = LoggerFactory.getLogger(ReservationMaintenanceService.class);
    private final ReservationMapper reservations;
    private final ResourceMapper resources;
    private final OccupancyService occupancy;
    private final ReservationNotifications notifications;
    private final ReservationSystemSettings settings;
    private final Clock clock;

    public ReservationMaintenanceService(ReservationMapper reservations,
                                         ResourceMapper resources,
                                         OccupancyService occupancy,
                                         ReservationNotifications notifications,
                                         ReservationSystemSettings settings,
                                         Clock clock) {
        this.reservations = reservations;
        this.resources = resources;
        this.occupancy = occupancy;
        this.notifications = notifications;
        this.settings = settings;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${campus.reservation.maintenance-scan-ms:60000}",
            initialDelayString = "${campus.reservation.maintenance-initial-delay-ms:30000}")
    @Transactional
    public void compensate() {
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDate date = now.toLocalDate();
        int minute = now.toLocalTime().getHour() * 60 + now.toLocalTime().getMinute();
        Actor system = new Actor(null, "system", "reservation-maintenance",
                List.of(), Set.of());
        expirePending(reservations.findDuePending(now), system);
        markNoShow(reservations.findDueNoShow(
                date, minute, settings.checkInGraceMinutes()), system);
        complete(reservations.findDueCompleted(date, minute), system);
    }

    private void expirePending(List<ReservationRecord> rows, Actor system) {
        for (ReservationRecord row : rows) {
            try {
                lockReservationDay(row);
                transition(row, "pending", "expired", "审批截止时间已到", "EXPIRE", system);
                occupancy.release("RESERVATION", row.id(), system);
                notifications.reservationChanged(withStatus(row, "expired"), system,
                        "RESERVATION_EXPIRED", "/p/M25?id=" + row.id());
            } catch (RuntimeException exception) {
                LOG.warn("Pending reservation expiry failed for {}", row.id());
            }
        }
    }

    private void markNoShow(List<ReservationRecord> rows, Actor system) {
        for (ReservationRecord row : rows) {
            try {
                lockReservationDay(row);
                transition(row, "confirmed", "no_show", "超过核销宽限期", "NO_SHOW", system);
                occupancy.release("RESERVATION", row.id(), system);
                notifications.reservationChanged(withStatus(row, "no_show"), system,
                        "RESERVATION_NO_SHOW", "/p/M25?id=" + row.id());
            } catch (RuntimeException exception) {
                LOG.warn("No-show transition failed for {}", row.id());
            }
        }
    }

    private void complete(List<ReservationRecord> rows, Actor system) {
        for (ReservationRecord row : rows) {
            try {
                if (row.checkedAt() == null) {
                    continue;
                }
                lockReservationDay(row);
                transition(row, "in_use", "completed", "使用时段结束", "COMPLETE", system);
                occupancy.release("RESERVATION", row.id(), system);
            } catch (RuntimeException exception) {
                LOG.warn("Reservation completion failed for {}", row.id());
            }
        }
    }

    private void transition(ReservationRecord row, String expected, String next, String reason,
                            String action, Actor actor) {
        int changed = reservations.updateStatus(row.id(), expected, next,
                row.version(), null, actor.accountId());
        if (changed != 1) {
            return;
        }
        reservations.insertAction(new ReservationActionRecord(
                Ids.next(), action, expected, next, reason, LocalDateTime.now(clock)),
                row.id(), actor.accountId());
    }

    private void lockReservationDay(ReservationRecord row) {
        ResourceRecord resource = resources.findById(row.resourceId());
        if (resource != null) {
            occupancy.lock(List.of(new OccupancyService.SpaceDay(
                    resource.roomId(), row.date())));
        }
    }

    private ReservationRecord withStatus(ReservationRecord row, String status) {
        return new ReservationRecord(row.id(), row.accountId(), row.owner(), row.resourceId(),
                row.roomId(), row.bizNo(), row.date(), row.startMinute(), row.endMinute(),
                row.people(), row.projector(), row.purpose(), status, row.version(),
                row.reviewDeadline(), row.checkedAt(), row.createdAt(), row.buildingCode(),
                row.reason());
    }
}
