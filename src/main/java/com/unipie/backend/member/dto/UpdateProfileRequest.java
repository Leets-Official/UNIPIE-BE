package com.unipie.backend.member.dto;

import com.unipie.backend.error.ApiError;
import tools.jackson.databind.JsonNode;

public record UpdateProfileRequest(String contactPhone, Boolean chatPushEnabled) {
    public static UpdateProfileRequest from(JsonNode input) {
        if (!input.isObject()) {
            throw ApiError.INVALID_INPUT_VALUE.exception();
        }
        JsonNode phone = input.get("contactPhone");
        JsonNode push = input.get("chatPushEnabled");
        int recognized = (phone == null ? 0 : 1) + (push == null ? 0 : 1);
        if (input.size() != recognized || phone != null && !phone.isString() || push != null && !push.isBoolean()) {
            throw ApiError.INVALID_INPUT_VALUE.exception();
        }
        String normalized = phone == null ? null : phone.asString().replace("-", "");
        if (normalized != null && !normalized.matches("010[0-9]{8}")) {
            throw ApiError.INVALID_INPUT_VALUE.exception();
        }
        return new UpdateProfileRequest(normalized, push == null ? null : push.asBoolean());
    }
}
