package com.campus.modules.dorm.dto;

/** Check-out: close the active stay. */
public record CheckoutRequest(Long endAt, String reason) {}
