package com.unipie.backend.calendar.repository;

import com.unipie.backend.calendar.entity.CalendarEvent;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface CalendarEventRepository extends JpaRepository<CalendarEvent, Long> {
    List<CalendarEvent> findByRoomIdAndStartAtLessThanEqualAndEndAtGreaterThanOrderByStartAtAscIdAsc(
            long roomId, LocalDateTime endInclusive, LocalDateTime startInclusive);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM CalendarEvent e WHERE e.id = :id")
    Optional<CalendarEvent> lockById(long id);
}
