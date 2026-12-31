package com.unipie.backend.teamroom.repository;

import com.unipie.backend.teamroom.entity.CalendarTeamRoom;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CalendarTeamRoomRepository extends JpaRepository<CalendarTeamRoom, Long> {
    @Query(value = """
            SELECT r.* FROM rooms r WHERE r.rooms_id = :roomId AND EXISTS (
                SELECT 1 FROM room_members rm
                JOIN member m ON m.member_id = rm.member_id AND m.deleted_at IS NULL
                WHERE rm.rooms_id = r.rooms_id
                AND rm.member_id = :memberId AND rm.left_at IS NULL
            )
            """, nativeQuery = true)
    Optional<CalendarTeamRoom> findForMember(long roomId, long memberId);

    @Query(value = """
            SELECT DISTINCT rm.member_id FROM room_members rm
            JOIN member m ON m.member_id = rm.member_id AND m.deleted_at IS NULL
            WHERE rm.rooms_id = :roomId AND rm.left_at IS NULL ORDER BY rm.member_id
            """, nativeQuery = true)
    List<Long> findCurrentMemberIds(long roomId);
}
