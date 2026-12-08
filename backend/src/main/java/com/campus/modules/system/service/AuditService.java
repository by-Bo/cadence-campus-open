package com.campus.modules.system.service;

import com.campus.common.util.Ids;
import com.campus.modules.system.mapper.SystemMapper;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

/** Appends security/audit events. Callers must pass redacted snapshots only. */
@Service
public class AuditService {
    private final SystemMapper mapper;

    public AuditService(SystemMapper mapper) {
        this.mapper = mapper;
    }

    public void record(String actorId, String role, String module, String action, String bizId,
                       String outcome, String before, String after, long durationMs) {
        mapper.insertAudit(Ids.next(), actorId, role, module, action, bizId, outcome,
                before, after, durationMs, MDC.get("traceId"));
    }

    public void record(String actorId, String role, String module, String action, String bizId,
                       String outcome) {
        record(actorId, role, module, action, bizId, outcome, null, null, 0);
    }
}
