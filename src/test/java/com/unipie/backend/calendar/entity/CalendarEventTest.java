package com.unipie.backend.calendar.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.unipie.backend.error.ApiError;
import com.unipie.backend.error.ApiException;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class CalendarEventTest {
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 4, 1, 9, 0);

    @Test
    void enforcesIntervalInvariantsOnSchedule() {
        var event = new CalendarEvent(1L, 10L, "회의", null, null, null, null, NOW);
        var start = LocalDateTime.of(2026, 4, 10, 10, 0);
        var end = LocalDateTime.of(2026, 4, 10, 11, 0);

        assertThatThrownBy(() -> event.schedule(end, start, NOW))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getError())
                .isEqualTo(ApiError.INVALID_INPUT_VALUE);
        assertThatThrownBy(() -> event.schedule(start.withNano(500), end, NOW)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> event.schedule(null, end, NOW)).isInstanceOf(ApiException.class);
        assertThat(event.scheduled()).isFalse();

        event.schedule(start, end, NOW);
        assertThat(event.scheduled()).isTrue();
        assertThat(event.getStartAt()).isEqualTo(start);
        assertThat(event.getEndAt()).isEqualTo(end);
    }

    @Test
    void enforcesCreatorOwnership() {
        var event = new CalendarEvent(1L, 10L, "회의", null, null, null, null, NOW);

        event.requireCreator(10L);
        assertThatThrownBy(() -> event.requireCreator(99L))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getError())
                .isEqualTo(ApiError.NOT_EVENT_CREATOR);
    }
}
