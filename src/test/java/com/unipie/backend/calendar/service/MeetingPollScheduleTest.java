package com.unipie.backend.calendar.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.unipie.backend.calendar.service.MeetingPollSchedule.RankedWindow;
import com.unipie.backend.calendar.service.MeetingPollSchedule.Slot;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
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

        // Unaligned start time
        assertThat(MeetingPollSchedule.plan(
                        List.of(date), LocalTime.of(10, 5), LocalTime.of(11, 0), 30, 15, deadline, NOW))
                .isEmpty();
        // Duration exceeds daily window
        assertThat(MeetingPollSchedule.plan(
                        List.of(date), LocalTime.of(10, 0), LocalTime.of(10, 30), 45, 15, deadline, NOW))
                .isEmpty();
        // Deadline not after now
        assertThat(MeetingPollSchedule.plan(List.of(date), LocalTime.of(10, 0), LocalTime.of(11, 0), 30, 15, NOW, NOW))
                .isEmpty();
        // Duplicate dates
        assertThat(MeetingPollSchedule.plan(
                        List.of(date, date), LocalTime.of(10, 0), LocalTime.of(11, 0), 30, 15, deadline, NOW))
                .isEmpty();
        // Sub-microsecond precision in deadline
        assertThat(MeetingPollSchedule.plan(
                        List.of(date), LocalTime.of(10, 0), LocalTime.of(11, 0), 30, 15, deadline.withNano(500), NOW))
                .isEmpty();
        // Out-of-range year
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
    void excludesGapsAndCrossDayWindowsWhenResolvingAndRecommending() {
        var schedule = MeetingPollSchedule.of(
                30,
                15,
                List.of(
                        // Contiguous 10:00..10:30
                        new Slot(1L, LocalDateTime.of(2026, 4, 10, 10, 0)),
                        new Slot(2L, LocalDateTime.of(2026, 4, 10, 10, 15)),
                        // Gap: 10:30 missing, 10:45 alone
                        new Slot(3L, LocalDateTime.of(2026, 4, 10, 10, 45)),
                        // Cross-day: 23:45 -> 00:00 next day
                        new Slot(4L, LocalDateTime.of(2026, 4, 10, 23, 45)),
                        new Slot(5L, LocalDateTime.of(2026, 4, 11, 0, 0))));

        assertThat(schedule.windowStartingAt(1L)).isPresent().get().satisfies(window -> {
            assertThat(window.startAt()).isEqualTo(LocalDateTime.of(2026, 4, 10, 10, 0));
            assertThat(window.endAt()).isEqualTo(LocalDateTime.of(2026, 4, 10, 10, 30));
        });
        assertThat(schedule.windowStartingAt(2L)).isEmpty();
        assertThat(schedule.windowStartingAt(3L)).isEmpty();
        assertThat(schedule.windowStartingAt(4L)).isEmpty();

        var recommendations = schedule.recommend(Map.of(
                1L, Set.of(10L),
                2L, Set.of(10L),
                3L, Set.of(10L, 20L),
                4L, Set.of(10L, 20L),
                5L, Set.of(10L, 20L)));

        assertThat(recommendations)
                .containsExactly(new RankedWindow(
                        1, 1L, LocalDateTime.of(2026, 4, 10, 10, 0), LocalDateTime.of(2026, 4, 10, 10, 30), 1));
    }

    @Test
    void ranksNonOverlappingTopThreeWindowsByCommonVotersThenStartTime() {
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

        // Window 2 (10:15-10:45) has 3 voters -> rank 1, excludes overlapping Window 1 & Window 3
        // Window 4 (10:45-11:15) has 2 voters, adjacent to 10:45 -> rank 2, excludes overlapping Window 5
        // Window 6 (11:15-11:45) has 1 voter (100L), adjacent to 11:15 -> rank 3, beats Window 7 by startAt
        var recommendations = schedule.recommend(Map.of(
                1L, Set.of(100L, 200L),
                2L, Set.of(100L, 200L, 300L),
                3L, Set.of(100L, 200L, 300L),
                4L, Set.of(100L, 200L),
                5L, Set.of(100L, 200L),
                6L, Set.of(100L, 200L),
                7L, Set.of(100L),
                8L, Set.of(100L)));

        assertThat(recommendations)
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
