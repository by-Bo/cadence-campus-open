package com.campus.modules.dorm.dto;

import java.util.List;

/** M17: my current placement plus recent stay history. */
public record DormMyView(String studentId, String studentName, boolean inDorm, StayView current,
                         List<StayView> history) {
    public DormMyView { history = List.copyOf(history); }
}
