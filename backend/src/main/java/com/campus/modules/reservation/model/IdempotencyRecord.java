package com.campus.modules.reservation.model;

public record IdempotencyRecord(
        String id,
        String payloadHash,
        String status,
        String resultSnapshot) {
}
