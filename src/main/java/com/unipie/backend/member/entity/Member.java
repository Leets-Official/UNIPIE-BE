package com.unipie.backend.member.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "member")
public class Member {
    @Id
    private Long memberId;

    private String name;
    private String university;
    private String department;
    private String phone;
    private boolean chatPushEnabled;
    private LocalDateTime deletedAt;
    private String provider;
    private String providerId;

    protected Member() {}

    public Long getMemberId() {
        return memberId;
    }

    public String getName() {
        return name;
    }

    public String getUniversity() {
        return university;
    }

    public String getDepartment() {
        return department;
    }

    public String getPhone() {
        return phone;
    }

    public boolean isChatPushEnabled() {
        return chatPushEnabled;
    }

    public void changePhone(String contactPhone) {
        phone = contactPhone;
    }

    public void changeChatPushSetting(boolean enabled) {
        chatPushEnabled = enabled;
    }
}
