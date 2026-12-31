package com.unipie.backend.inquiry.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "inquiries")
public class Inquiry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "inquiry_id")
    private Long id;

    private long memberId;
    private String title;

    @Column(columnDefinition = "TEXT")
    private String message;

    private LocalDateTime createdAt;

    protected Inquiry() {}

    public Inquiry(long memberId, String title, String message, LocalDateTime createdAt) {
        this.memberId = memberId;
        this.title = title;
        this.message = message;
        this.createdAt = createdAt;
    }

    public long getId() {
        return id;
    }
}
