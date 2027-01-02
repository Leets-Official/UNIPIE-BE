package com.unipie.backend.calendar.service;

import com.unipie.backend.config.ApiTemporalPolicy;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

final class MeetingPollSchedule {
    private static final int RECOMMENDATION_LIMIT = 3;

    private final int durationMinutes;
    private final int slotIntervalMinutes;
    private final List<Slot> slots;
    private final Map<LocalDateTime, Slot> slotsByStart;

    private MeetingPollSchedule(int durationMinutes, int slotIntervalMinutes, List<Slot> slots) {
        this.durationMinutes = durationMinutes;
        this.slotIntervalMinutes = slotIntervalMinutes;
        this.slots = List.copyOf(slots);
        slotsByStart = this.slots.stream().collect(Collectors.toMap(Slot::startAt, Function.identity()));
    }

    static MeetingPollSchedule of(int durationMinutes, int slotIntervalMinutes, List<Slot> slots) {
        return new MeetingPollSchedule(durationMinutes, slotIntervalMinutes, slots);
    }

    static Optional<SlotPlan> plan(
            List<LocalDate> candidateDates,
            LocalTime dayStart,
            LocalTime dayEnd,
            int durationMinutes,
            int slotIntervalMinutes,
            LocalDateTime deadlineAt,
            LocalDateTime now) {
        if (!hasValidDates(candidateDates)
                || !hasValidTimeRange(dayStart, dayEnd, durationMinutes, slotIntervalMinutes)
                || !hasValidDeadline(deadlineAt, now)) {
            return Optional.empty();
        }
        var sortedDates = candidateDates.stream().sorted().toList();
        var slotStarts = sortedDates.stream()
                .flatMap(date -> Stream.iterate(
                                dayStart, time -> time.isBefore(dayEnd), time -> time.plusMinutes(slotIntervalMinutes))
                        .map(date::atTime))
                .toList();
        return Optional.of(new SlotPlan(
                sortedDates.getFirst().atTime(dayStart), sortedDates.getLast().atTime(dayEnd), slotStarts));
    }

    private static boolean hasValidDates(List<LocalDate> candidateDates) {
        return candidateDates != null
                && !candidateDates.isEmpty()
                && new HashSet<>(candidateDates).size() == candidateDates.size()
                && candidateDates.stream().allMatch(ApiTemporalPolicy::fitsDate);
    }

    private static boolean hasValidTimeRange(
            LocalTime dayStart, LocalTime dayEnd, int durationMinutes, int slotIntervalMinutes) {
        return dayStart != null
                && dayEnd != null
                && slotIntervalMinutes > 0
                && durationMinutes > 0
                && dayStart.getMinute() % slotIntervalMinutes == 0
                && dayEnd.getMinute() % slotIntervalMinutes == 0
                && durationMinutes % slotIntervalMinutes == 0
                && durationMinutes <= Duration.between(dayStart, dayEnd).toMinutes();
    }

    private static boolean hasValidDeadline(LocalDateTime deadlineAt, LocalDateTime now) {
        return deadlineAt != null
                && now != null
                && deadlineAt.isAfter(now)
                && ApiTemporalPolicy.fitsDateTime(deadlineAt);
    }

    Optional<Window> windowStartingAt(long startSlotId) {
        return slots.stream()
                .filter(slot -> slot.id() == startSlotId)
                .findFirst()
                .flatMap(this::completeWindow);
    }

    Tally tally(List<Vote> votes, Optional<Long> viewerParticipantId) {
        Map<Long, Set<Long>> votersBySlot = votes.stream()
                .collect(Collectors.groupingBy(
                        Vote::timeSlotId, Collectors.mapping(Vote::participantId, Collectors.toSet())));
        var slotTallies = slots.stream()
                .map(slot -> new SlotTally(
                        slot.id(),
                        slot.startAt(),
                        votersBySlot.getOrDefault(slot.id(), Set.of()).size()))
                .toList();
        var viewerSlotIds = viewerParticipantId
                .map(viewerId -> votes.stream()
                        .filter(vote -> vote.participantId() == viewerId)
                        .map(Vote::timeSlotId)
                        .distinct()
                        .sorted()
                        .toList())
                .orElse(List.of());
        return new Tally(slotTallies, viewerSlotIds, recommend(votersBySlot));
    }

    private List<RankedWindow> recommend(Map<Long, Set<Long>> votersBySlot) {
        var candidates = slots.stream()
                .map(this::completeWindow)
                .flatMap(Optional::stream)
                .map(window -> new Candidate(window, countAvailableVoters(window, votersBySlot)))
                .filter(candidate -> candidate.count() > 0)
                .sorted(Comparator.comparingInt(Candidate::count)
                        .reversed()
                        .thenComparing(candidate -> candidate.window().startAt()))
                .toList();

        List<Candidate> selected = new ArrayList<>();
        for (Candidate candidate : candidates) {
            if (selected.size() == RECOMMENDATION_LIMIT) {
                break;
            }
            if (selected.stream().noneMatch(other -> candidate.window().overlaps(other.window()))) {
                selected.add(candidate);
            }
        }
        return IntStream.range(0, selected.size())
                .mapToObj(index -> {
                    var chosen = selected.get(index);
                    var window = chosen.window();
                    return new RankedWindow(
                            index + 1, window.startSlotId(), window.startAt(), window.endAt(), chosen.count());
                })
                .toList();
    }

    private Optional<Window> completeWindow(Slot first) {
        if (slotIntervalMinutes <= 0 || durationMinutes <= 0 || durationMinutes % slotIntervalMinutes != 0) {
            return Optional.empty();
        }
        var start = first.startAt();
        var end = start.plusMinutes(durationMinutes);
        if (!start.toLocalDate().equals(end.minusNanos(1).toLocalDate())) {
            return Optional.empty();
        }
        List<Long> slotIds = new ArrayList<>();
        for (int offset = 0; offset < durationMinutes; offset += slotIntervalMinutes) {
            var slot = slotsByStart.get(start.plusMinutes(offset));
            if (slot == null) {
                return Optional.empty();
            }
            slotIds.add(slot.id());
        }
        return Optional.of(new Window(first.id(), start, end, List.copyOf(slotIds)));
    }

    private static int countAvailableVoters(Window window, Map<Long, Set<Long>> votersBySlot) {
        Set<Long> firstVoters = votersBySlot.getOrDefault(window.startSlotId(), Set.of());
        return (int) firstVoters.stream()
                .filter(voter -> window.slotIds().stream()
                        .skip(1)
                        .allMatch(slotId ->
                                votersBySlot.getOrDefault(slotId, Set.of()).contains(voter)))
                .count();
    }

    record Slot(long id, LocalDateTime startAt) {}

    record Vote(long timeSlotId, long participantId) {}

    record SlotTally(long timeSlotId, LocalDateTime startAt, int availableCount) {}

    record Tally(List<SlotTally> slots, List<Long> viewerSlotIds, List<RankedWindow> recommendations) {}

    record SlotPlan(LocalDateTime rangeStart, LocalDateTime rangeEnd, List<LocalDateTime> slotStarts) {}

    record Window(long startSlotId, LocalDateTime startAt, LocalDateTime endAt, List<Long> slotIds) {
        boolean overlaps(Window other) {
            return startAt.isBefore(other.endAt()) && endAt.isAfter(other.startAt());
        }
    }

    record RankedWindow(int rank, long startSlotId, LocalDateTime startAt, LocalDateTime endAt, int availableCount) {}

    private record Candidate(Window window, int count) {}
}
