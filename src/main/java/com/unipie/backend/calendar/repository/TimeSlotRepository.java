package com.unipie.backend.calendar.repository;

import com.unipie.backend.calendar.entity.TimeSlot;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TimeSlotRepository extends JpaRepository<TimeSlot, Long> {
    List<TimeSlot> findByMeetingPollIdOrderByStartAtAsc(long pollId);

    long countByMeetingPollIdAndIdIn(long pollId, Collection<Long> ids);
}
