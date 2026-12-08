package com.campus.modules.leave.model;

import java.time.LocalDateTime;

/** Row of sys_idempotency_record used by retryable leave writes. */
public class IdempotencyRow {
    public String id;
    public String accountId;
    public String bizType;
    public String idemKey;
    public String payloadHash;
    public String status;
    public String resultSnapshot;
    public LocalDateTime createdAt;
}
