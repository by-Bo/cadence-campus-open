package com.campus.modules.dorm.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.constant.CampusConstants;
import com.campus.common.exception.BizException;
import com.campus.common.util.Ids;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.dorm.dto.BedView;
import com.campus.modules.dorm.dto.CheckInRequest;
import com.campus.modules.dorm.dto.CheckoutRequest;
import com.campus.modules.dorm.dto.DormMyView;
import com.campus.modules.dorm.dto.DormRoomView;
import com.campus.modules.dorm.dto.StayView;
import com.campus.modules.dorm.dto.TransferRequest;
import com.campus.modules.dorm.mapper.DormMapper;
import com.campus.modules.dorm.model.DormBedRow;
import com.campus.modules.dorm.model.DormRoomRow;
import com.campus.modules.dorm.model.DormStayRow;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Housing ledger. A bed and a student can each hold only one active stay; the swap closes the
 * previous record and allocates the new bed inside one transaction so a failure rolls both back.
 */
@Service
public class DormService {

    private static final String CHECK_IN = "CHECK_IN";
    private static final String TRANSFER = "TRANSFER";

    private final DormMapper mapper;

    public DormService(DormMapper mapper) { this.mapper = mapper; }

    // ---------------------------------------------------------------- M17

    public DormMyView my(Actor actor) {
        requireStudent(actor);
        DormStayRow current = mapper.selectActiveStayByStudent(actor.accountId());
        List<DormStayRow> history = mapper.selectStayHistory(actor.accountId());
        String studentName = current != null ? current.studentName
                : history.stream().map(row -> row.studentName).filter(name -> name != null).findFirst().orElse(null);
        return new DormMyView(actor.accountId(), studentName, current != null,
                current == null ? null : stay(current),
                history.stream().map(this::stay).toList());
    }

    // ---------------------------------------------------------------- A20

    public PageResult<DormRoomView> rooms(Actor actor, String building, PageQuery query) {
        requireManager(actor);
        long total = mapper.countRooms(blankToNull(building));
        List<DormRoomView> items = mapper.selectRooms(blankToNull(building), query.offset(), query.size())
                .stream().map(row -> room(row, List.of())).toList();
        return PageResult.of(items, total, query);
    }

    public DormRoomView roomDetail(Actor actor, String roomId) {
        requireManager(actor);
        DormRoomRow row = resolveRoom(roomId);
        if (row == null) throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        List<DormBedRow> beds = mapper.selectBeds(row.spaceId);
        return room(row, beds.stream().map(this::bed).toList());
    }

    // ---------------------------------------------------------------- A21 stays

    public PageResult<StayView> stays(Actor actor, PageQuery query, Boolean active, String studentId,
                                      String building) {
        requireManager(actor);
        long total = mapper.countStayPage(active, blankToNull(studentId), blankToNull(building));
        List<StayView> items = mapper.selectStayPage(active, blankToNull(studentId), blankToNull(building),
                        query.offset(), query.size())
                .stream().map(this::stay).toList();
        return PageResult.of(items, total, query);
    }

    public StayView stayDetail(Actor actor, String id) {
        requireManager(actor);
        DormStayRow row = mapper.selectStayById(id);
        if (row == null) throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        return stay(row);
    }

    @Transactional
    public StayView checkIn(Actor actor, CheckInRequest request) {
        requireManager(actor);
        if (request == null || blankToNull(request.bedId()) == null || blankToNull(request.studentId()) == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "床位与学生不能为空");
        }
        LocalDateTime startsAt = request.startsAt() == null
                ? LocalDateTime.now(CampusConstants.CAMPUS_ZONE) : toLocal(request.startsAt());
        if (mapper.countEnabledStudent(request.studentId()) == 0) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND, "学生账号不存在或已停用");
        }
        DormBedRow bed = mapper.lockBed(request.bedId());
        if (bed == null) throw new BizException(ErrorCode.BIZ_NOT_FOUND, "床位不存在");
        if (Boolean.FALSE.equals(bed.enabled)) throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "该床位已停用");
        DormStayRow bedOccupant = mapper.selectActiveStayByBed(bed.id);
        if (bedOccupant != null) throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "该床位已有在住学生");
        DormStayRow studentStay = mapper.selectActiveStayByStudent(request.studentId());
        if (studentStay != null) throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "该学生已有在住床位");

        String id = Ids.next();
        mapper.insertStay(id, bed.id, request.studentId(), startsAt, CHECK_IN, trimReason(request.reason()),
                actor.accountId());
        return stay(mapper.selectStayById(id));
    }

    @Transactional
    public StayView transfer(Actor actor, String stayId, TransferRequest request) {
        requireManager(actor);
        if (request == null || blankToNull(request.newBedId()) == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "新床位不能为空");
        }
        DormStayRow current = mapper.selectActiveStayById(stayId);
        if (current == null) throw new BizException(ErrorCode.BIZ_NOT_FOUND, "在住记录不存在或已退宿");
        if (current.bedId.equals(request.newBedId())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "新床位与当前床位相同");
        }
        LocalDateTime effectiveAt = request.effectiveAt() == null
                ? LocalDateTime.now(CampusConstants.CAMPUS_ZONE) : toLocal(request.effectiveAt());
        if (effectiveAt.isBefore(current.startsAt)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "调宿生效时间不能早于原入住时间");
        }
        // Lock both beds in a stable order to avoid deadlocks between concurrent swaps.
        List<String> lockIds = new ArrayList<>(List.of(current.bedId, request.newBedId()));
        lockIds.sort(Comparator.naturalOrder());
        for (String bedId : lockIds) mapper.lockBed(bedId);

        DormBedRow newBed = mapper.selectBed(request.newBedId());
        if (newBed == null) throw new BizException(ErrorCode.BIZ_NOT_FOUND, "新床位不存在");
        if (Boolean.FALSE.equals(newBed.enabled)) throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "新床位已停用");
        DormStayRow occupant = mapper.selectActiveStayByBed(newBed.id);
        if (occupant != null) throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "新床位已有在住学生");

        int closed = mapper.closeStay(current.id, effectiveAt, actor.accountId());
        if (closed == 0) throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "原住宿记录已被变更，请刷新");

        String newId = Ids.next();
        mapper.insertStay(newId, newBed.id, current.studentId, effectiveAt, TRANSFER,
                trimReason(request.reason()), actor.accountId());
        return stay(mapper.selectStayById(newId));
    }

    @Transactional
    public StayView checkout(Actor actor, String stayId, CheckoutRequest request) {
        requireManager(actor);
        DormStayRow current = mapper.selectActiveStayById(stayId);
        if (current == null) throw new BizException(ErrorCode.BIZ_NOT_FOUND, "在住记录不存在或已退宿");
        LocalDateTime endAt = request == null || request.endAt() == null
                ? LocalDateTime.now(CampusConstants.CAMPUS_ZONE) : toLocal(request.endAt());
        if (endAt.isBefore(current.startsAt)) throw new BizException(ErrorCode.PARAM_INVALID, "退宿时间不能早于入住时间");
        int closed = mapper.closeStay(current.id, endAt, actor.accountId());
        if (closed == 0) throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "住宿记录已被变更，请刷新");
        return stay(mapper.selectStayById(current.id));
    }

    // ---------------------------------------------------------------- helpers

    private DormRoomRow resolveRoom(String roomId) {
        if (roomId == null || roomId.isBlank()) return null;
        DormRoomRow byCode = mapper.selectRoomByCode(roomId);
        return byCode != null ? byCode : mapper.selectRoomBySpaceId(roomId);
    }

    private DormRoomView room(DormRoomRow row, List<BedView> beds) {
        return new DormRoomView(row.spaceId, row.roomCode, row.roomName, row.buildingCode, row.floorNo,
                row.capacity, row.bedCount == null ? 0 : row.bedCount, row.occupiedCount == null ? 0 : row.occupiedCount,
                !Boolean.FALSE.equals(row.enabled), beds);
    }

    private BedView bed(DormBedRow row) {
        return new BedView(row.id, row.bedCode, !Boolean.FALSE.equals(row.enabled), row.activeStayId != null,
                row.activeStudentId, row.activeStudentName, epochNullable(row.occupiedSince));
    }

    private StayView stay(DormStayRow row) {
        return new StayView(row.id, row.studentId, row.studentName, row.bedId, row.bedCode, row.roomCode,
                row.roomName, row.buildingCode, row.floorNo, epoch(row.startsAt), epochNullable(row.endsAt),
                row.endsAt == null, row.stayType, row.changeReason);
    }

    private void requireStudent(Actor actor) {
        if (actor == null) throw new BizException(ErrorCode.AUTH_UNAUTHORIZED);
        if (!String.valueOf(actor.role()).equalsIgnoreCase("student")) {
            throw new BizException(ErrorCode.AUTH_FORBIDDEN, "仅学生可以查看本人宿舍");
        }
    }

    private void requireManager(Actor actor) {
        if (actor == null) throw new BizException(ErrorCode.AUTH_UNAUTHORIZED);
        String role = String.valueOf(actor.role());
        if (!(role.equalsIgnoreCase("logistics") || role.equalsIgnoreCase("admin"))) {
            throw new BizException(ErrorCode.AUTH_FORBIDDEN, "仅后勤管理员或系统管理员可以管理宿舍");
        }
    }

    private static LocalDateTime toLocal(long epochMillis) {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMillis), CampusConstants.CAMPUS_ZONE);
    }

    private static long epoch(LocalDateTime time) {
        return time == null ? 0L : time.atZone(CampusConstants.CAMPUS_ZONE).toInstant().toEpochMilli();
    }

    private static Long epochNullable(LocalDateTime time) {
        return time == null ? null : epoch(time);
    }

    private static String trimReason(String reason) {
        if (reason == null) return null;
        String value = reason.trim();
        if (value.isEmpty()) return null;
        if (value.length() > 500) throw new BizException(ErrorCode.PARAM_INVALID, "说明不能超过 500 字");
        return value;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
