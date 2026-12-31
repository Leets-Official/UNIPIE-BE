package com.unipie.backend.member.dto;

import com.unipie.backend.member.entity.Member;

public record ProfileResponse(
        String name, String school, String department, String contactPhone, boolean chatPushEnabled) {
    public static ProfileResponse from(Member member) {
        return new ProfileResponse(
                member.getName(),
                member.getUniversity(),
                member.getDepartment(),
                member.getPhone(),
                member.isChatPushEnabled());
    }
}
