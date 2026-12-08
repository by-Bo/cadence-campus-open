package com.campus.modules.reservation.dto;

import java.util.List;

/** Success is sent in Result.data (200); conflict in Result.data (409). */
public sealed interface BookingOutcome permits BookingOutcome.Success, BookingOutcome.Conflict {
    String kind();
    record Success(String kind, ReceiptView receipt) implements BookingOutcome {
        public Success(ReceiptView receipt) { this("success", receipt); }
    }
    record Conflict(String kind, int start, int end, List<RoomView> alternatives) implements BookingOutcome {
        public Conflict(int start, int end, List<RoomView> alternatives) {
            this("conflict", start, end, List.copyOf(alternatives));
        }
    }
}
