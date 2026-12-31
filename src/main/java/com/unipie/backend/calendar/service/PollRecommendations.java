package com.unipie.backend.calendar.service;

import com.unipie.backend.calendar.dto.PollResponse.Recommendation;
import com.unipie.backend.calendar.service.PollMeetingWindows.Window;
import com.unipie.backend.config.TimeConfig;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;

final class PollRecommendations {
    private static final int LIMIT = 3;

    private PollRecommendations() {}

    static List<Recommendation> calculate(PollMeetingWindows windows, Map<Long, Set<Long>> votersBySlot) {
        var candidates = windows.completeWindows()
                .map(window -> new Candidate(window, countAvailableVoters(window, votersBySlot)))
                .filter(candidate -> candidate.count() > 0)
                .sorted(Comparator.comparingInt(Candidate::count)
                        .reversed()
                        .thenComparing(candidate -> candidate.window().startAt()))
                .toList();

        List<Candidate> selected = new ArrayList<>();
        for (Candidate candidate : candidates) {
            if (selected.size() == LIMIT) {
                break;
            }
            if (selected.stream().noneMatch(other -> candidate.window().overlaps(other.window()))) {
                selected.add(candidate);
            }
        }
        return IntStream.range(0, selected.size())
                .mapToObj(index -> selected.get(index).toRecommendation(index + 1))
                .toList();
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

    private record Candidate(Window window, int count) {
        Recommendation toRecommendation(int rank) {
            return new Recommendation(
                    rank,
                    window.startSlotId(),
                    window.startAt().atOffset(TimeConfig.API_OFFSET),
                    window.endAt().atOffset(TimeConfig.API_OFFSET),
                    count);
        }
    }
}
