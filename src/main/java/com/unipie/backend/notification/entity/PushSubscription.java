package com.unipie.backend.notification.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "push_subscriptions")
public class PushSubscription {
    @Id
    private Long pushSubscriptionId;

    private long memberId;
    private String platform;
    private String token;
    private String p256dh;
    private String auth;

    protected PushSubscription() {}
}
