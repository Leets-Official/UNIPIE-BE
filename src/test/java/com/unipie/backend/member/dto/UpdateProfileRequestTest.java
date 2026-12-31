package com.unipie.backend.member.dto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.exc.MismatchedInputException;
import tools.jackson.databind.json.JsonMapper;

class UpdateProfileRequestTest {
    private final JsonMapper mapper = JsonMapper.builder().build();

    @Test
    void deserializesPartialProfileUpdateAndPreservesFalseVsOmitted() {
        var empty = mapper.readValue("{}", UpdateProfileRequest.class);
        assertThat(empty.contactPhone()).isNull();
        assertThat(empty.chatPushEnabled()).isNull();

        var pushOff = mapper.readValue("{\"chatPushEnabled\": false}", UpdateProfileRequest.class);
        assertThat(pushOff.contactPhone()).isNull();
        assertThat(pushOff.chatPushEnabled()).isFalse();

        var phoneOnly = mapper.readValue("{\"contactPhone\": \"010-9999-8888\"}", UpdateProfileRequest.class);
        assertThat(phoneOnly.contactPhone()).isEqualTo("01099998888");
        assertThat(phoneOnly.chatPushEnabled()).isNull();
    }

    @Test
    void rejectsExplicitNullUnknownFieldsAndWrongTypes() {
        assertThatThrownBy(() -> mapper.readValue("{\"contactPhone\": null}", UpdateProfileRequest.class))
                .isInstanceOf(MismatchedInputException.class);
        assertThatThrownBy(() -> mapper.readValue("{\"chatPushEnabled\": null}", UpdateProfileRequest.class))
                .isInstanceOf(MismatchedInputException.class);
        assertThatThrownBy(() -> mapper.readValue("{\"unknown\": \"x\"}", UpdateProfileRequest.class))
                .isInstanceOf(MismatchedInputException.class);
        assertThatThrownBy(() -> mapper.readValue("{\"chatPushEnabled\": \"false\"}", UpdateProfileRequest.class))
                .isInstanceOf(MismatchedInputException.class);
        assertThatThrownBy(() -> mapper.readValue("{\"contactPhone\": 1012345678}", UpdateProfileRequest.class))
                .isInstanceOf(MismatchedInputException.class);
        assertThatThrownBy(() -> mapper.readValue("{\"contactPhone\": \"011-1234-5678\"}", UpdateProfileRequest.class))
                .isInstanceOf(MismatchedInputException.class);
        assertThatThrownBy(() -> mapper.readValue("[]", UpdateProfileRequest.class))
                .isInstanceOf(MismatchedInputException.class);
    }
}
