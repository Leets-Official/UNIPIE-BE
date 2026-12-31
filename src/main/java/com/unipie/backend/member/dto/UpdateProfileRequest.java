package com.unipie.backend.member.dto;

import com.unipie.backend.member.entity.Member;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.annotation.JsonDeserialize;

@JsonDeserialize(using = UpdateProfileRequest.Deserializer.class)
public record UpdateProfileRequest(String contactPhone, Boolean chatPushEnabled) {

    public static class Deserializer extends ValueDeserializer<UpdateProfileRequest> {

        @Override
        public UpdateProfileRequest deserialize(JsonParser parser, DeserializationContext context) {
            JsonNode input = context.readTree(parser);
            if (!input.isObject()) {
                return context.reportInputMismatch(UpdateProfileRequest.class, "프로필 수정 요청은 JSON 객체여야 합니다.");
            }
            JsonNode phone = input.get("contactPhone");
            JsonNode push = input.get("chatPushEnabled");
            int recognized = (phone == null ? 0 : 1) + (push == null ? 0 : 1);
            if (input.size() != recognized || phone != null && !phone.isString() || push != null && !push.isBoolean()) {
                return context.reportInputMismatch(UpdateProfileRequest.class, "허용되지 않는 필드이거나 null 또는 잘못된 타입입니다.");
            }
            String normalizedPhone = null;
            if (phone != null) {
                normalizedPhone = Member.normalizePhone(phone.asString()).orElse(null);
                if (normalizedPhone == null) {
                    return context.reportInputMismatch(UpdateProfileRequest.class, "연락처 형식이 올바르지 않습니다.");
                }
            }
            return new UpdateProfileRequest(normalizedPhone, push == null ? null : push.asBoolean());
        }
    }
}
