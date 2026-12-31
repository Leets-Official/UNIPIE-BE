package com.unipie.backend.calendar.repository;

import com.unipie.backend.calendar.entity.MeetingPoll;
import com.unipie.backend.calendar.enums.MeetingPollStatus;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface MeetingPollRepository extends JpaRepository<MeetingPoll, Long> {
    interface PollingEvent {
        long getEventId();

        long getPollId();

        String getTitle();

        java.time.LocalDateTime getDeadlineAt();

        MeetingPollStatus getStatus();
    }

    boolean existsByEventId(long eventId);

    @Query("""
            SELECT e.id AS eventId, p.id AS pollId, e.title AS title, p.deadlineAt AS deadlineAt, p.status AS status
            FROM MeetingPoll p JOIN CalendarEvent e ON e.id = p.eventId
            WHERE e.roomId = :roomId AND e.startAt IS NULL AND p.status IN :statuses
            ORDER BY e.id
            """)
    List<PollingEvent> findPollingEvents(long roomId, List<MeetingPollStatus> statuses);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM MeetingPoll p WHERE p.id = :id")
    Optional<MeetingPoll> lockById(long id);
}
