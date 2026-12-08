package com.campus.modules.leave.dto;

import java.util.List;

/** Mobile/teacher write request. Times are real instants in epoch millis (Asia/Shanghai). */
public record LeaveCreateRequest(Long startsAt, Long endsAt, String reason, String contactPhone,
                                 List<String> attachmentIds) {
    public LeaveCreateRequest { attachmentIds = attachmentIds == null ? List.of() : List.copyOf(attachmentIds); }
}
