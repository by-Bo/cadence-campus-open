package com.campus.modules.reservation.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.framework.security.AuthContext.Scope;
import com.campus.modules.reservation.model.ReservationRecord;
import com.campus.modules.reservation.model.ResourceRecord;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class ReservationAccess {
    private static final Set<String> STAFF_ROLES = Set.of("admin", "operator", "logistics");

    public void requireReservationRead(Actor actor, ReservationRecord reservation) {
        if (!reservation.accountId().equals(actor.accountId()) && !canManage(actor)) {
            throw new BizException(ErrorCode.AUTH_FORBIDDEN);
        }
        if (!reservation.accountId().equals(actor.accountId())) {
            requireSpace(actor, reservation.buildingCode());
        }
    }

    public void requireReservationOwner(Actor actor, ReservationRecord reservation) {
        if (!reservation.accountId().equals(actor.accountId())) {
            throw new BizException(ErrorCode.AUTH_FORBIDDEN);
        }
    }

    public void requireResourceManage(Actor actor, ResourceRecord resource) {
        requireStaff(actor, "resource:manage");
        requireSpace(actor, resource.buildingCode());
    }

    public void requireReservationManage(Actor actor, ReservationRecord reservation) {
        requireStaff(actor, "reservation:manage");
        requireSpace(actor, reservation.buildingCode());
    }

    public void requireCheckIn(Actor actor, ReservationRecord reservation, boolean backfill) {
        requireStaff(actor, backfill ? "reservation:checkin:backfill" : "reservation:checkin");
        requireSpace(actor, reservation.buildingCode());
    }

    public void requireAdminQueue(Actor actor) {
        requireStaff(actor, "reservation:manage");
    }

    public boolean canManage(Actor actor) {
        return STAFF_ROLES.contains(normalize(actor.role()))
                || actor.permissions().contains("reservation:manage")
                || actor.permissions().contains("reservation:checkin");
    }

    public List<String> scopeBuildings(Actor actor) {
        if (isAdmin(actor)
                || actor.permissions().contains("reservation:manage:all")
                || actor.scopes().stream().anyMatch(scope -> "ALL".equalsIgnoreCase(scope.type()))) {
            return null;
        }
        List<String> buildings = actor.scopes().stream()
                .filter(scope -> "BUILDING".equalsIgnoreCase(scope.type()))
                .map(Scope::id)
                .filter(id -> id != null && !id.isBlank())
                .distinct()
                .toList();
        if (buildings.isEmpty()) {
            throw new BizException(ErrorCode.AUTH_FORBIDDEN, "当前身份没有预约管理范围");
        }
        return buildings;
    }

    private void requireStaff(Actor actor, String permission) {
        if (!STAFF_ROLES.contains(normalize(actor.role()))
                && !actor.permissions().contains(permission)) {
            throw new BizException(ErrorCode.AUTH_FORBIDDEN);
        }
    }

    private void requireSpace(Actor actor, String buildingCode) {
        if (isAdmin(actor) || buildingCode == null
                || actor.scopes().stream().anyMatch(scope -> "ALL".equalsIgnoreCase(scope.type()))) {
            return;
        }
        boolean allowed = actor.scopes().stream().anyMatch(scope ->
                ("BUILDING".equalsIgnoreCase(scope.type())
                        && buildingCode.equalsIgnoreCase(scope.id()))
                        || ("SPACE".equalsIgnoreCase(scope.type())
                        && buildingCode.equalsIgnoreCase(scope.id())));
        if (!allowed) {
            throw new BizException(ErrorCode.AUTH_FORBIDDEN);
        }
    }

    private boolean isAdmin(Actor actor) {
        return "admin".equals(normalize(actor.role()));
    }

    private String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT);
    }
}
