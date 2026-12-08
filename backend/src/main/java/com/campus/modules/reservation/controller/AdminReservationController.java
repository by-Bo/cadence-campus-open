package com.campus.modules.reservation.controller;

import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.api.Result;
import com.campus.common.constant.CampusConstants;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.reservation.dto.AvailabilityView;
import com.campus.modules.reservation.dto.CheckInRequest;
import com.campus.modules.reservation.dto.CheckInResult;
import com.campus.modules.reservation.dto.ClosureRequest;
import com.campus.modules.reservation.dto.OpenRuleRequest;
import com.campus.modules.reservation.dto.OpenRuleView;
import com.campus.modules.reservation.dto.ReceiptView;
import com.campus.modules.reservation.dto.ReservationDecisionRequest;
import com.campus.modules.reservation.dto.ResourceAdminView;
import com.campus.modules.reservation.dto.ResourceRequest;
import com.campus.modules.reservation.service.ActorResolver;
import com.campus.modules.reservation.service.ReservationService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/admin")
public class AdminReservationController {
    private final ReservationService reservations;
    private final ActorResolver actors;

    public AdminReservationController(ReservationService reservations, ActorResolver actors) {
        this.reservations = reservations;
        this.actors = actors;
    }

    @GetMapping("/resources")
    public Result<PageResult<ResourceAdminView>> resources(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String building,
            @RequestParam(required = false) Boolean enabled) {
        return Result.ok(reservations.resources(
                new PageQuery(page, size), building, enabled, actors.requireActor()));
    }

    @PostMapping("/resources")
    public Result<ResourceAdminView> createResource(
            @Valid @RequestBody ResourceRequest request) {
        return Result.ok(reservations.createResource(request, actors.requireActor()));
    }

    @GetMapping("/resources/{resourceId}")
    public Result<ResourceAdminView> resource(@PathVariable String resourceId) {
        return Result.ok(reservations.resource(resourceId, actors.requireActor()));
    }

    @PutMapping("/resources/{resourceId}")
    public Result<ResourceAdminView> updateResource(
            @PathVariable String resourceId,
            @Valid @RequestBody ResourceRequest request) {
        return Result.ok(reservations.updateResource(
                resourceId, request, actors.requireActor()));
    }

    @GetMapping("/resources/{resourceId}/calendar")
    public Result<AvailabilityView> calendar(
            @PathVariable String resourceId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return Result.ok(reservations.calendar(resourceId, date, actors.requireActor()));
    }

    @PostMapping("/resources/{resourceId}/closures")
    public Result<Void> close(
            @PathVariable String resourceId,
            @Valid @RequestBody ClosureRequest request) {
        reservations.closeResource(resourceId, request, actors.requireActor());
        return Result.ok(null);
    }

    @PostMapping("/resources/{resourceId}/closures/reopen")
    public Result<Void> reopen(
            @PathVariable String resourceId,
            @Valid @RequestBody ClosureRequest request) {
        reservations.reopenResource(resourceId, request, actors.requireActor());
        return Result.ok(null);
    }

    @GetMapping("/open-rules")
    public Result<List<OpenRuleView>> openRules(@RequestParam String resourceId) {
        return Result.ok(reservations.openRules(resourceId, actors.requireActor()));
    }

    @PutMapping("/open-rules")
    public Result<List<OpenRuleView>> saveOpenRules(
            @Valid @RequestBody OpenRuleRequest request) {
        return Result.ok(reservations.saveOpenRules(request, actors.requireActor()));
    }

    @GetMapping("/reservations")
    public Result<PageResult<ReceiptView>> reservations(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String spaceId,
            @RequestParam(required = false) String status) {
        return Result.ok(reservations.adminReservations(
                new PageQuery(page, size), date, spaceId, status, actors.requireActor()));
    }

    @GetMapping("/reservations/{id}")
    public Result<ReceiptView> reservation(@PathVariable String id) {
        return Result.ok(reservations.reservation(id, actors.requireActor()));
    }

    @PostMapping("/reservations/{id}/decision")
    public Result<ReceiptView> decision(
            @PathVariable String id,
            @Valid @RequestBody ReservationDecisionRequest request,
            @RequestHeader(CampusConstants.IDEMPOTENCY_HEADER) String idempotencyKey) {
        return Result.ok(reservations.decision(id, request, idempotencyKey));
    }

    @PostMapping("/reservations/check-in")
    public Result<CheckInResult> checkIn(
            @Valid @RequestBody CheckInRequest request,
            @RequestHeader(CampusConstants.IDEMPOTENCY_HEADER) String idempotencyKey) {
        return Result.ok(reservations.checkIn(request, idempotencyKey));
    }
}
