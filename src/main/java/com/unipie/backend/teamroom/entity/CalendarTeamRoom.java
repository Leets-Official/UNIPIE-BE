package com.unipie.backend.teamroom.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "rooms")
public class CalendarTeamRoom {
    @Id
    @Column(name = "rooms_id")
    private Long id;

    @Column(name = "dead_line")
    private LocalDateTime deadline;

    private String status;

    protected CalendarTeamRoom() {}

    public boolean closedAt(LocalDateTime now) {
        return "CLOSED".equals(status) || !now.isBefore(deadline.plusDays(7));
    }
}
