package com.unipie.backend.member.dto;

public record ProfileResponse(
        String name, String school, String department, String contactPhone, boolean chatPushEnabled) {}
