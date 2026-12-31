package com.unipie.backend.calendar.repository;

import com.unipie.backend.calendar.entity.PollParticipant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PollParticipantRepository extends JpaRepository<PollParticipant, Long> {
    interface Participant {
        long getId();

        long getMemberId();

        String getName();

        LocalDateTime getVotedAt();
    }

    Optional<PollParticipant> findByMeetingPollIdAndMemberId(long pollId, long memberId);

    @Query(value = """
            SELECT p.poll_participant_id AS id, p.member_id AS memberId, m.name AS name, p.voted_at AS votedAt
            FROM poll_participants p JOIN member m ON m.member_id = p.member_id AND m.deleted_at IS NULL
            WHERE p.meeting_poll_id = :pollId AND EXISTS (
                SELECT 1 FROM room_members rm WHERE rm.rooms_id = :roomId AND rm.member_id = p.member_id
                AND rm.left_at IS NULL
            ) ORDER BY p.member_id
            """, nativeQuery = true)
    List<Participant> findCurrentParticipants(long pollId, long roomId);
}
