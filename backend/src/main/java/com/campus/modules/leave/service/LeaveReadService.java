package com.campus.modules.leave.service;
import java.time.LocalDateTime;
import java.util.List;
import com.campus.framework.security.AuthContext.Actor;
public interface LeaveReadService {
    List<ApprovedLeave> approved(String studentId, LocalDateTime from, LocalDateTime until, Actor actor);
    record ApprovedLeave(String id, String studentId, LocalDateTime startsAt, LocalDateTime endsAt) {}
}
