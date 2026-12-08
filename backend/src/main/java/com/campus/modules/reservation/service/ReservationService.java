package com.campus.modules.reservation.service;

import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.reservation.dto.AvailabilityView;
import com.campus.modules.reservation.dto.BookingOutcome;
import com.campus.modules.reservation.dto.BookingRequest;
import com.campus.modules.reservation.dto.CheckInRequest;
import com.campus.modules.reservation.dto.CheckInResult;
import com.campus.modules.reservation.dto.ClosureRequest;
import com.campus.modules.reservation.dto.IdempotencyStateView;
import com.campus.modules.reservation.dto.OpenRuleRequest;
import com.campus.modules.reservation.dto.OpenRuleView;
import com.campus.modules.reservation.dto.ReceiptView;
import com.campus.modules.reservation.dto.ReservationDecisionRequest;
import com.campus.modules.reservation.dto.ResourceAdminView;
import com.campus.modules.reservation.dto.ResourceRequest;
import java.time.LocalDate;
import java.util.List;

public interface ReservationService {
    BookingOutcome.Success book(BookingRequest request, String idempotencyKey);

    IdempotencyStateView reconcile(String idempotencyKey, Actor actor);

    PageResult<ReceiptView> ownReservations(PageQuery page, LocalDate date, Actor actor);

    ReceiptView reservation(String id, Actor actor);

    ReceiptView cancel(String id, String reason, String idempotencyKey);

    PageResult<ReceiptView> adminReservations(PageQuery page, LocalDate date, String spaceId,
                                               String status, Actor actor);

    ReceiptView decision(String id, ReservationDecisionRequest request, String idempotencyKey);

    CheckInResult checkIn(CheckInRequest request, String idempotencyKey);

    PageResult<ResourceAdminView> resources(PageQuery page, String building, Boolean enabled,
                                            Actor actor);

    ResourceAdminView resource(String resourceId, Actor actor);

    ResourceAdminView createResource(ResourceRequest request, Actor actor);

    ResourceAdminView updateResource(String resourceId, ResourceRequest request, Actor actor);

    List<OpenRuleView> openRules(String resourceId, Actor actor);

    List<OpenRuleView> saveOpenRules(OpenRuleRequest request, Actor actor);

    AvailabilityView calendar(String resourceId, LocalDate date, Actor actor);

    void closeResource(String resourceId, ClosureRequest request, Actor actor);

    void reopenResource(String resourceId, ClosureRequest request, Actor actor);
}
