package com.unipie.backend.teamroom.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "rooms")
public class TeamRoom {
    private static final int CLOSURE_GRACE_DAYS = 7;

    @Id
    @Column(name = "rooms_id")
    private Long id;

    @Column(name = "dead_line")
    private LocalDateTime deadline;

    private String status;

    protected TeamRoom() {}

    TeamRoom(Long id, LocalDateTime deadline, String status) {
        this.id = id;
        this.deadline = deadline;
        this.status = status;
    }

    public boolean closedAt(LocalDateTime now) {
        return "CLOSED".equals(status) || !now.isBefore(deadline.plusDays(CLOSURE_GRACE_DAYS));
    }
}
