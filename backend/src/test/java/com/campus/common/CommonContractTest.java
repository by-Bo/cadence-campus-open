package com.campus.common;

import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.api.Result;
import com.campus.common.exception.BizException;
import com.campus.common.util.TimeSlots;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class CommonContractTest {
    @Test
    void validatesTimeSlotsAndPagination() {
        var day = LocalDate.of(2026, 11, 25);
        var window = TimeSlots.fromDuration(day, 840, 60);
        assertThat(window.starts()).hasSize(12).first().isEqualTo(840);
        assertThat(window.overlaps(TimeSlots.fromDuration(day, 900, 60))).isFalse();
        assertThat(window.overlaps(TimeSlots.fromDuration(day, 870, 60))).isTrue();
        assertThatThrownBy(() -> TimeSlots.fromDuration(day, 841, 60)).isInstanceOf(BizException.class);
        var page = new PageQuery(3, 20);
        assertThat(page.offset()).isEqualTo(40);
        assertThat(PageResult.of(List.of("room"), 41, page).totalPages()).isEqualTo(3);
        assertThatThrownBy(() -> new PageQuery(0, 20)).isInstanceOf(BizException.class);
        assertThat(Result.ok("room").code()).isEqualTo(ErrorCode.OK.name());
    }
}
