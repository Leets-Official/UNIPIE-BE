package com.unipie.backend.calendar.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.unipie.backend.calendar.enums.MeetingPollStatus;
import com.unipie.backend.error.ApiError;
import com.unipie.backend.error.ApiException;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class MeetingPollTest {
    private static final LocalDateTime CREATED = LocalDateTime.of(2026, 4, 1, 9, 0);
    private static final LocalDateTime DEADLINE = LocalDateTime.of(2026, 4, 5, 18, 0);

    @Test
    void transitionsFromCollectingToWaitingConfirmAtDeadline() {
        var poll = new MeetingPoll(
                1L, LocalDateTime.of(2026, 4, 10, 10, 0), LocalDateTime.of(2026, 4, 10, 12, 0), DEADLINE, 30, CREATED);

        assertThat(poll.statusAt(DEADLINE.minusSeconds(1))).isEqualTo(MeetingPollStatus.COLLECTING);
        assertThat(poll.statusAt(DEADLINE)).isEqualTo(MeetingPollStatus.WAITING_CONFIRM);
    }

    @Test
    void confirmsOnlyAfterDeadlineAndClosesPollAfterConfirmation() {
        var poll = new MeetingPoll(
                1L, LocalDateTime.of(2026, 4, 10, 10, 0), LocalDateTime.of(2026, 4, 10, 12, 0), DEADLINE, 30, CREATED);

        assertThatThrownBy(() -> poll.confirm(DEADLINE.minusMinutes(1)))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getError())
                .isEqualTo(ApiError.POLL_NOT_CONFIRMABLE);

        poll.requireOpen();
        poll.confirm(DEADLINE);
        assertThat(poll.statusAt(DEADLINE)).isEqualTo(MeetingPollStatus.CONFIRMED);

        assertThatThrownBy(poll::requireOpen)
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getError())
                .isEqualTo(ApiError.POLL_CLOSED);
        assertThatThrownBy(() -> poll.confirm(DEADLINE.plusHours(1)))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getError())
                .isEqualTo(ApiError.POLL_NOT_CONFIRMABLE);
    }
}
