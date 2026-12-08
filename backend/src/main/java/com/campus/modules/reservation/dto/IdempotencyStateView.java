package com.campus.modules.reservation.dto;

public record IdempotencyStateView(String state, ReceiptView receipt) {
}
