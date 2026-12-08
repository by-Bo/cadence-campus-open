package com.campus.common.constant;

import java.time.ZoneId;
import java.util.Set;

public final class CampusConstants {
    public static final ZoneId CAMPUS_ZONE = ZoneId.of("Asia/Shanghai");
    public static final int SLOT_MINUTES = 5;
    public static final String TRACE_HEADER = "X-Trace-Id";
    public static final String IDEMPOTENCY_HEADER = "Idempotency-Key";
    public static final Set<String> ROLES = Set.of("student", "teacher", "counselor", "academic",
            "logistics", "technician", "operator", "admin");
    private CampusConstants() {}
}
