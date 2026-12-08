package com.campus.modules.reservation.dto;
import java.time.LocalDate;
import java.util.List;
public record ReceiptView(String id, String roomId, LocalDate date, int start, int duration, int people,
                          boolean projector, String purpose, String status, String owner,
                          Long createdAt, Long checkedAt, String reason, List<String> history) {}
