package com.unipie.backend.teamroom.service;

import com.unipie.backend.error.ApiError;
import com.unipie.backend.teamroom.repository.TeamRoomRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class TeamRoomAccessService {
    private final TeamRoomRepository rooms;

    public TeamRoomAccessService(TeamRoomRepository rooms) {
        this.rooms = rooms;
    }

    public void requireMember(long roomId, long memberId, ApiError notFoundError) {
        rooms.findForMember(roomId, memberId).orElseThrow(notFoundError::exception);
    }

    public void requireWritableMember(long roomId, long memberId, LocalDateTime now, ApiError notFoundError) {
        var room = rooms.findForMember(roomId, memberId).orElseThrow(notFoundError::exception);
        if (room.closedAt(now)) {
            throw ApiError.TEAM_ROOM_CLOSED.exception();
        }
    }

    public List<Long> currentMemberIds(long roomId) {
        return rooms.findCurrentMemberIds(roomId);
    }
}
