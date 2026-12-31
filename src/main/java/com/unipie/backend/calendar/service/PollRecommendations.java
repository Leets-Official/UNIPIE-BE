package com.unipie.backend.calendar.service;

import com.unipie.backend.calendar.dto.PollResponse.Recommendation;
import com.unipie.backend.calendar.entity.MeetingPoll;
import com.unipie.backend.calendar.entity.TimeSlot;
import com.unipie.backend.config.TimeConfig;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class PollRecommendations {
    private static final int LIMIT = 3;

    private PollRecommendations() {}

    static List<Recommendation> calculate(
            MeetingPoll poll,
            List<TimeSlot> slots,
            Map<LocalDateTime, TimeSlot> byStart,
            Map<Long, Set<Long>> votersBySlot) {
        int size = poll.getDurationMinutes() / poll.getSlotIntervalMinutes();
        List<Candidate> candidates = new ArrayList<>();
        for (TimeSlot slot : slots) {
            var window = PollSlotRange.window(poll, slot, byStart);
            if (window.size() != size) {
                continue;
            }
            int count = countAvailableVoters(window, votersBySlot);
            if (count > 0) {
                candidates.add(new Candidate(
                        slot.getId(),
                        slot.getStartAt().atOffset(TimeConfig.API_OFFSET),
                        slot.getStartAt().plusMinutes(poll.getDurationMinutes()).atOffset(TimeConfig.API_OFFSET),
                        count));
            }
        }
        candidates.sort(Comparator.comparingInt(Candidate::count).reversed().thenComparing(Candidate::start));
        List<Recommendation> result = new ArrayList<>();
        for (Candidate candidate : candidates) {
            if (result.size() == LIMIT) {
                break;
            }
            if (result.stream()
                    .noneMatch(other -> candidate.start().isBefore(other.endAt())
                            && candidate.end().isAfter(other.startAt()))) {
                result.add(new Recommendation(
                        result.size() + 1, candidate.slotId(), candidate.start(), candidate.end(), candidate.count()));
            }
        }
        return List.copyOf(result);
    }

    private static int countAvailableVoters(List<TimeSlot> window, Map<Long, Set<Long>> votersBySlot) {
        Set<Long> firstVoters = votersBySlot.getOrDefault(window.getFirst().getId(), Set.of());
        return (int) firstVoters.stream()
                .filter(voter -> window.stream()
                        .skip(1)
                        .allMatch(slot -> votersBySlot
                                .getOrDefault(slot.getId(), Set.of())
                                .contains(voter)))
                .count();
    }

    private record Candidate(long slotId, OffsetDateTime start, OffsetDateTime end, int count) {}
}
