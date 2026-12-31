package com.unipie.backend.notification.entity;

import com.unipie.backend.notification.dto.NotificationResponse.Item;
import com.unipie.backend.notification.dto.NotificationResponse.Read;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "notifications")
public class Notification {
    @Id
    @Column(name = "notification_id")
    private Long id;

    @Column(name = "rooms_id")
    private long roomId;

    private long memberId;
    private String type;
    private Long targetId;
    private String message;
    private LocalDateTime readAt;
    private LocalDateTime createdAt;

    protected Notification() {}

    public Long getId() {
        return id;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public Item toItem() {
        return new Item(id, type, roomId, targetId, message, readAt != null, createdAt);
    }

    public void markRead(LocalDateTime now) {
        if (readAt == null) {
            readAt = now;
        }
    }

    public Read toReadResponse() {
        return new Read(type, roomId, targetId);
    }
}
