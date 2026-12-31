package com.unipie.backend.member.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.unipie.backend.error.ApiError;
import com.unipie.backend.error.ApiException;
import org.junit.jupiter.api.Test;

class MemberTest {

    @Test
    void normalizesAndEnforcesPhoneFormat() {
        var member = new Member();
        member.changePhone("010-1234-5678");
        assertThat(member.getPhone()).isEqualTo("01012345678");

        assertThatThrownBy(() -> member.changePhone("011-1234-5678"))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getError())
                .isEqualTo(ApiError.INVALID_INPUT_VALUE);
        assertThatThrownBy(() -> member.changePhone("010-1234-567")).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> member.changePhone(null)).isInstanceOf(ApiException.class);
        assertThat(member.getPhone()).isEqualTo("01012345678");
    }
}
