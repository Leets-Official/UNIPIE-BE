package com.unipie.backend.calendar.service;

import com.unipie.backend.calendar.entity.MeetingPoll;
import com.unipie.backend.calendar.entity.TimeSlot;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

final class PollMeetingWindows {
    private final int duration;
    private final int interval;
    private final List<TimeSlot> slots;
    private final Map<LocalDateTime, TimeSlot> slotsByStart;

    PollMeetingWindows(MeetingPoll poll, List<TimeSlot> slots) {
        duration = poll.getDurationMinutes();
        interval = poll.getSlotIntervalMinutes();
        this.slots = List.copyOf(slots);
        slotsByStart = this.slots.stream().collect(Collectors.toMap(TimeSlot::getStartAt, Function.identity()));
    }

    Optional<Window> startingAt(long startSlotId) {
        return slots.stream()
                .filter(slot -> slot.getId() == startSlotId)
                .findFirst()
                .flatMap(this::completeWindow);
    }

    Stream<Window> completeWindows() {
        return slots.stream().map(this::completeWindow).flatMap(Optional::stream);
    }

    private Optional<Window> completeWindow(TimeSlot first) {
        if (interval <= 0 || duration <= 0 || duration % interval != 0) {
            return Optional.empty();
        }
        var start = first.getStartAt();
        var end = start.plusMinutes(duration);
        if (!start.toLocalDate().equals(end.minusNanos(1).toLocalDate())) {
            return Optional.empty();
        }
        List<Long> slotIds = new ArrayList<>();
        for (int offset = 0; offset < duration; offset += interval) {
            var slot = slotsByStart.get(start.plusMinutes(offset));
            if (slot == null) {
                return Optional.empty();
            }
            slotIds.add(slot.getId());
        }
        return Optional.of(new Window(start, end, List.copyOf(slotIds)));
    }

    record Window(LocalDateTime startAt, LocalDateTime endAt, List<Long> slotIds) {
        long startSlotId() {
            return slotIds.getFirst();
        }

        boolean overlaps(Window other) {
            return startAt.isBefore(other.endAt()) && endAt.isAfter(other.startAt());
        }
    }
}
