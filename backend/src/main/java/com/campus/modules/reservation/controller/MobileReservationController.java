package com.campus.modules.reservation.controller;

import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.api.Result;
import com.campus.common.constant.CampusConstants;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.reservation.dto.AvailabilityQuery;
import com.campus.modules.reservation.dto.AvailabilityView;
import com.campus.modules.reservation.dto.BookingOutcome;
import com.campus.modules.reservation.dto.BookingRequest;
import com.campus.modules.reservation.dto.IdempotencyStateView;
import com.campus.modules.reservation.dto.ReceiptView;
import com.campus.modules.reservation.dto.ReservationCancelRequest;
import com.campus.modules.reservation.service.ActorResolver;
import com.campus.modules.reservation.service.ReservationService;
import com.campus.modules.reservation.service.RoomAvailabilityService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/mobile")
public class MobileReservationController {
    private final ReservationService reservations;
    private final RoomAvailabilityService availability;
    private final ActorResolver actors;

    public MobileReservationController(ReservationService reservations,
                                       RoomAvailabilityService availability,
                                       ActorResolver actors) {
        this.reservations = reservations;
        this.availability = availability;
        this.actors = actors;
    }

    @GetMapping("/rooms/availability")
    public Result<RoomAvailabilityService.SearchResult> searchRooms(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Integer start,
            @RequestParam int duration,
            @RequestParam int people,
            @RequestParam(defaultValue = "false") boolean projector,
            @RequestParam(required = false) String building) {
        Actor actor = actors.requireActor();
        return Result.ok(availability.search(
                new AvailabilityQuery(date, start, duration, people, projector, building), actor));
    }

    @GetMapping("/rooms/{roomId}/availability")
    public Result<AvailabilityView> roomAvailability(
            @PathVariable String roomId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return Result.ok(availability.availability(roomId, date, actors.requireActor()));
    }

    @PostMapping("/reservations")
    public Result<BookingOutcome.Success> book(
            @Valid @RequestBody BookingRequest request,
            @RequestHeader(CampusConstants.IDEMPOTENCY_HEADER) String idempotencyKey) {
        return Result.ok(reservations.book(request, idempotencyKey));
    }

    @GetMapping("/reservations/by-idempotency/{key}")
    public Result<IdempotencyStateView> reconcile(@PathVariable String key) {
        return Result.ok(reservations.reconcile(key, actors.requireActor()));
    }

    @GetMapping("/reservations")
    public Result<PageResult<ReceiptView>> mine(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return Result.ok(reservations.ownReservations(
                new PageQuery(page, size), date, actors.requireActor()));
    }

    @GetMapping("/reservations/{id}")
    public Result<ReceiptView> detail(@PathVariable String id) {
        return Result.ok(reservations.reservation(id, actors.requireActor()));
    }

    @PostMapping("/reservations/{id}/cancel")
    public Result<ReceiptView> cancel(
            @PathVariable String id,
            @RequestBody(required = false) ReservationCancelRequest request,
            @RequestHeader(CampusConstants.IDEMPOTENCY_HEADER) String idempotencyKey) {
        return Result.ok(reservations.cancel(
                id, request == null ? null : request.reason(), idempotencyKey));
    }
}
