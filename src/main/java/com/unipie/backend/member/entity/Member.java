package com.unipie.backend.member.entity;

import com.unipie.backend.error.ApiError;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.Optional;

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

    public static Optional<String> normalizePhone(String contactPhone) {
        if (contactPhone == null) {
            return Optional.empty();
        }
        String normalized = contactPhone.replace("-", "");
        return normalized.matches("010[0-9]{8}") ? Optional.of(normalized) : Optional.empty();
    }

    public void changePhone(String contactPhone) {
        phone = normalizePhone(contactPhone).orElseThrow(ApiError.INVALID_INPUT_VALUE::exception);
    }

    public void changeChatPushSetting(boolean enabled) {
        chatPushEnabled = enabled;
    }
}
