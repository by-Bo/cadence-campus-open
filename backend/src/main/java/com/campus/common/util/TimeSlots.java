package com.campus.common.util;

import com.campus.common.api.ErrorCode;
import com.campus.common.constant.CampusConstants;
import com.campus.common.exception.BizException;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;

public final class TimeSlots {
    private TimeSlots() {}
    public record Window(LocalDate date, int start, int end) {
        public Window {
            Objects.requireNonNull(date);
            int step = CampusConstants.SLOT_MINUTES;
            if (start < 0 || end > 1440 || start >= end || start % step != 0 || end % step != 0) {
                throw new BizException(ErrorCode.PARAM_TIME_SLOT);
            }
        }
        public List<Integer> starts() {
            return IntStream.iterate(start, minute -> minute < end,
                    minute -> minute + CampusConstants.SLOT_MINUTES).boxed().toList();
        }
        public boolean overlaps(Window other) {
            return date.equals(other.date) && start < other.end && other.start < end;
        }
    }
    public static Window fromDuration(LocalDate date, int start, int duration) {
        if (duration <= 0 || duration > 1440 || start < 0 || start > 1440 - duration) {
            throw new BizException(ErrorCode.PARAM_TIME_SLOT);
        }
        return new Window(date, start, start + duration);
    }
}
