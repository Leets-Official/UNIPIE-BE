package com.unipie.backend.calendar.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.unipie.backend.calendar.service.MeetingPollSchedule.RankedWindow;
import com.unipie.backend.calendar.service.MeetingPollSchedule.Slot;
import com.unipie.backend.calendar.service.MeetingPollSchedule.SlotTally;
import com.unipie.backend.calendar.service.MeetingPollSchedule.Vote;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class MeetingPollScheduleTest {
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 4, 1, 9, 0);

    @Test
    void plansChronologicalSlotsForValidMultiDayInput() {
        var plan = MeetingPollSchedule.plan(
                        List.of(LocalDate.of(2026, 4, 12), LocalDate.of(2026, 4, 10)),
                        LocalTime.of(10, 0),
                        LocalTime.of(11, 0),
                        30,
                        15,
                        LocalDateTime.of(2026, 4, 9, 18, 0),
                        NOW)
                .orElseThrow();

        assertThat(plan.rangeStart()).isEqualTo(LocalDateTime.of(2026, 4, 10, 10, 0));
        assertThat(plan.rangeEnd()).isEqualTo(LocalDateTime.of(2026, 4, 12, 11, 0));
        assertThat(plan.slotStarts())
                .containsExactly(
                        LocalDateTime.of(2026, 4, 10, 10, 0),
                        LocalDateTime.of(2026, 4, 10, 10, 15),
                        LocalDateTime.of(2026, 4, 10, 10, 30),
                        LocalDateTime.of(2026, 4, 10, 10, 45),
                        LocalDateTime.of(2026, 4, 12, 10, 0),
                        LocalDateTime.of(2026, 4, 12, 10, 15),
                        LocalDateTime.of(2026, 4, 12, 10, 30),
                        LocalDateTime.of(2026, 4, 12, 10, 45));
    }

    @Test
    void rejectsInvalidPlanInputs() {
        var date = LocalDate.of(2026, 4, 10);
        var deadline = LocalDateTime.of(2026, 4, 9, 18, 0);

        assertThat(MeetingPollSchedule.plan(
                        List.of(date), LocalTime.of(10, 5), LocalTime.of(11, 0), 30, 15, deadline, NOW))
                .isEmpty();
        assertThat(MeetingPollSchedule.plan(
                        List.of(date), LocalTime.of(10, 0), LocalTime.of(10, 30), 45, 15, deadline, NOW))
                .isEmpty();
        assertThat(MeetingPollSchedule.plan(List.of(date), LocalTime.of(10, 0), LocalTime.of(11, 0), 30, 15, NOW, NOW))
                .isEmpty();
        assertThat(MeetingPollSchedule.plan(
                        List.of(date, date), LocalTime.of(10, 0), LocalTime.of(11, 0), 30, 15, deadline, NOW))
                .isEmpty();
        assertThat(MeetingPollSchedule.plan(
                        List.of(date), LocalTime.of(10, 0), LocalTime.of(11, 0), 30, 15, deadline.withNano(500), NOW))
                .isEmpty();
        assertThat(MeetingPollSchedule.plan(
                        List.of(LocalDate.of(999, 12, 31)),
                        LocalTime.of(10, 0),
                        LocalTime.of(11, 0),
                        30,
                        15,
                        deadline,
                        NOW))
                .isEmpty();
    }

    @Test
    void excludesGapsAndCrossDayWindowsWhenResolvingAndTallying() {
        var schedule = MeetingPollSchedule.of(
                30,
                15,
                List.of(
                        new Slot(1L, LocalDateTime.of(2026, 4, 10, 10, 0)),
                        new Slot(2L, LocalDateTime.of(2026, 4, 10, 10, 15)),
                        new Slot(3L, LocalDateTime.of(2026, 4, 10, 10, 45)),
                        new Slot(4L, LocalDateTime.of(2026, 4, 10, 23, 45)),
                        new Slot(5L, LocalDateTime.of(2026, 4, 11, 0, 0))));

        assertThat(schedule.windowStartingAt(1L)).isPresent().get().satisfies(window -> {
            assertThat(window.startAt()).isEqualTo(LocalDateTime.of(2026, 4, 10, 10, 0));
            assertThat(window.endAt()).isEqualTo(LocalDateTime.of(2026, 4, 10, 10, 30));
        });
        assertThat(schedule.windowStartingAt(2L)).isEmpty();
        assertThat(schedule.windowStartingAt(3L)).isEmpty();
        assertThat(schedule.windowStartingAt(4L)).isEmpty();

        var tally = schedule.tally(
                List.of(
                        new Vote(5L, 10L),
                        new Vote(1L, 10L),
                        new Vote(2L, 10L),
                        new Vote(3L, 10L),
                        new Vote(3L, 20L),
                        new Vote(4L, 10L),
                        new Vote(4L, 20L),
                        new Vote(5L, 20L)),
                Optional.of(10L));

        assertThat(tally.slots())
                .containsExactly(
                        new SlotTally(1L, LocalDateTime.of(2026, 4, 10, 10, 0), 1),
                        new SlotTally(2L, LocalDateTime.of(2026, 4, 10, 10, 15), 1),
                        new SlotTally(3L, LocalDateTime.of(2026, 4, 10, 10, 45), 2),
                        new SlotTally(4L, LocalDateTime.of(2026, 4, 10, 23, 45), 2),
                        new SlotTally(5L, LocalDateTime.of(2026, 4, 11, 0, 0), 2));
        assertThat(tally.viewerSlotIds()).containsExactly(1L, 2L, 3L, 4L, 5L);
        assertThat(tally.recommendations())
                .containsExactly(new RankedWindow(
                        1, 1L, LocalDateTime.of(2026, 4, 10, 10, 0), LocalDateTime.of(2026, 4, 10, 10, 30), 1));
    }

    @Test
    void talliesNonOverlappingTopThreeAndHandlesNonParticipantViewers() {
        var schedule = MeetingPollSchedule.of(
                30,
                15,
                List.of(
                        new Slot(1L, LocalDateTime.of(2026, 4, 10, 10, 0)),
                        new Slot(2L, LocalDateTime.of(2026, 4, 10, 10, 15)),
                        new Slot(3L, LocalDateTime.of(2026, 4, 10, 10, 30)),
                        new Slot(4L, LocalDateTime.of(2026, 4, 10, 10, 45)),
                        new Slot(5L, LocalDateTime.of(2026, 4, 10, 11, 0)),
                        new Slot(6L, LocalDateTime.of(2026, 4, 10, 11, 15)),
                        new Slot(7L, LocalDateTime.of(2026, 4, 10, 11, 30)),
                        new Slot(8L, LocalDateTime.of(2026, 4, 10, 11, 45))));

        var votes = List.of(
                new Vote(1L, 100L),
                new Vote(1L, 200L),
                new Vote(2L, 100L),
                new Vote(2L, 200L),
                new Vote(2L, 300L),
                new Vote(3L, 100L),
                new Vote(3L, 200L),
                new Vote(3L, 300L),
                new Vote(4L, 100L),
                new Vote(4L, 200L),
                new Vote(5L, 100L),
                new Vote(5L, 200L),
                new Vote(6L, 100L),
                new Vote(6L, 200L),
                new Vote(7L, 100L),
                new Vote(8L, 100L));

        var tally = schedule.tally(votes, Optional.empty());

        assertThat(tally.viewerSlotIds()).isEmpty();
        assertThat(tally.recommendations())
                .containsExactly(
                        new RankedWindow(
                                1, 2L, LocalDateTime.of(2026, 4, 10, 10, 15), LocalDateTime.of(2026, 4, 10, 10, 45), 3),
                        new RankedWindow(
                                2, 4L, LocalDateTime.of(2026, 4, 10, 10, 45), LocalDateTime.of(2026, 4, 10, 11, 15), 2),
                        new RankedWindow(
                                3,
                                6L,
                                LocalDateTime.of(2026, 4, 10, 11, 15),
                                LocalDateTime.of(2026, 4, 10, 11, 45),
                                1));
    }
}
