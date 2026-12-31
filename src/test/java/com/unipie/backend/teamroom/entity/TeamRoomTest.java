package com.unipie.backend.teamroom.entity;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class TeamRoomTest {
    private static final LocalDateTime DEADLINE = LocalDateTime.of(2026, 4, 10, 12, 0);

    @Test
    void remainsOpenUntilSevenDaysAfterDeadlineWhenStatusIsOpen() {
        var room = new TeamRoom(1L, DEADLINE, "OPEN");

        assertThat(room.closedAt(DEADLINE.plusDays(6).plusHours(23).plusMinutes(59)))
                .isFalse();
        assertThat(room.closedAt(DEADLINE.plusDays(7))).isTrue();
        assertThat(room.closedAt(DEADLINE.plusDays(8))).isTrue();
    }

    @Test
    void isClosedImmediatelyWhenStatusIsClosed() {
        var room = new TeamRoom(1L, DEADLINE, "CLOSED");

        assertThat(room.closedAt(DEADLINE.minusDays(5))).isTrue();
    }
}
