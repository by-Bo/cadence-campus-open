package com.campus.modules.reservation.service;

import com.campus.common.constant.CampusConstants;
import com.campus.common.exception.BizException;
import com.campus.common.api.ErrorCode;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.reservation.dto.ReceiptView;
import com.campus.modules.reservation.mapper.ReservationMapper;
import com.campus.modules.reservation.model.ReservationActionRecord;
import com.campus.modules.reservation.model.ReservationRecord;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReservationReadServiceImpl implements ReservationReadService {
    private static final ZoneId ZONE = CampusConstants.CAMPUS_ZONE;
    private final ReservationMapper reservations;
    private final ReservationAccess access;

    public ReservationReadServiceImpl(ReservationMapper reservations, ReservationAccess access) {
        this.reservations = reservations;
        this.access = access;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReceiptView> ownReservations(LocalDate date, Actor actor) {
        return reservations.findOwn(actor.accountId(), date, 0, 100)
                .stream().map(this::receipt).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<OccupancyFact> occupancyFacts(LocalDate from, LocalDate through, Actor actor) {
        if (from == null || through == null || from.isAfter(through)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "统计日期范围无效");
        }
        return reservations.findOccupancyFacts(from, through, access.scopeBuildings(actor));
    }

    private ReceiptView receipt(ReservationRecord record) {
        List<String> history = reservations.findActions(record.id()).stream()
                .map(this::historyText).toList();
        return new ReceiptView(
                record.id(), record.roomId(), record.date(), record.startMinute(),
                record.endMinute() - record.startMinute(), record.people(), record.projector(),
                record.purpose(), record.status(), record.owner(),
                record.createdAt() == null ? null
                        : record.createdAt().atZone(ZONE).toInstant().toEpochMilli(),
                record.checkedAt() == null ? null
                        : record.checkedAt().atZone(ZONE).toInstant().toEpochMilli(),
                record.reason(), history);
    }

    private String historyText(ReservationActionRecord action) {
        return action.reason() == null || action.reason().isBlank()
                ? action.actionCode() : action.actionCode() + "：" + action.reason();
    }
}
