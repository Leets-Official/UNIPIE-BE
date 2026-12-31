package com.unipie.backend.progress.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "roles")
public class CalendarRole {
    @Id
    private Long roleId;

    private String title;
    private LocalDate dueDate;

    @Column(name = "rooms_id")
    private long roomId;

    protected CalendarRole() {}
}
