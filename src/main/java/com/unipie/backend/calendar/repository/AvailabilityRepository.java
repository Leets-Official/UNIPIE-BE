package com.unipie.backend.calendar.repository;

import com.unipie.backend.calendar.entity.Availability;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface AvailabilityRepository extends JpaRepository<Availability, Long> {
    List<Availability> findByPollParticipantIdIn(Collection<Long> participantIds);

    @Modifying
    @Query("DELETE FROM Availability a WHERE a.pollParticipantId = :participantId")
    void deleteSelections(long participantId);
}
