package com.campus.modules.reservation.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import com.campus.modules.reservation.service.OccupancyService.Conflict;
import java.util.List;

public class OccupancyConflictException extends BizException {
    private final List<Conflict> conflicts;

    public OccupancyConflictException(List<Conflict> conflicts) {
        super(ErrorCode.BIZ_CONFLICT_OCCUPANCY, ErrorCode.BIZ_CONFLICT_OCCUPANCY.message(),
                List.copyOf(conflicts));
        this.conflicts = List.copyOf(conflicts);
    }

    public List<Conflict> conflicts() {
        return conflicts;
    }
}
