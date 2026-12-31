package com.unipie.backend.member.entity;

import com.unipie.backend.member.dto.ProfileResponse;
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

    protected Member() {}

    public ProfileResponse toProfile() {
        return new ProfileResponse(name, university, department, phone, chatPushEnabled);
    }

    public void changePhone(String contactPhone) {
        phone = contactPhone;
    }

    public void changeChatPushSetting(boolean enabled) {
        chatPushEnabled = enabled;
    }
}
