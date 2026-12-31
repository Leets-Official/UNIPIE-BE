package com.unipie.backend.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import org.junit.jupiter.api.Test;

class ApiTemporalPolicyTest {

    @Test
    void convertsLocalDateTimeToApiOffset() {
        var local = LocalDateTime.of(2026, 4, 10, 14, 30);

        assertThat(ApiTemporalPolicy.toApiOffset(local))
                .isEqualTo(OffsetDateTime.of(2026, 4, 10, 14, 30, 0, 0, ZoneOffset.ofHours(9)));
    }

    @Test
    void parsesIsoDateTimeWithOrWithoutOffsetIntoKstLocalDateTime() {
        assertThat(ApiTemporalPolicy.parseApiDateTime("2026-04-10T05:30:00Z"))
                .isEqualTo(LocalDateTime.of(2026, 4, 10, 14, 30));
        assertThat(ApiTemporalPolicy.parseApiDateTime("2026-04-10T14:30:00+09:00"))
                .isEqualTo(LocalDateTime.of(2026, 4, 10, 14, 30));
        assertThat(ApiTemporalPolicy.parseApiDateTime("2026-04-10T14:30:00"))
                .isEqualTo(LocalDateTime.of(2026, 4, 10, 14, 30));
        assertThatThrownBy(() -> ApiTemporalPolicy.parseApiDateTime("2026/04/10"))
                .isInstanceOf(DateTimeParseException.class);
    }

    @Test
    void validatesMysqlDateAndMicrosecondDateTimeBounds() {
        assertThat(ApiTemporalPolicy.fitsDate(LocalDate.of(1000, 1, 1))).isTrue();
        assertThat(ApiTemporalPolicy.fitsDate(LocalDate.of(9999, 12, 31))).isTrue();
        assertThat(ApiTemporalPolicy.fitsDate(LocalDate.of(999, 12, 31))).isFalse();
        assertThat(ApiTemporalPolicy.fitsDate(LocalDate.of(10000, 1, 1))).isFalse();

        assertThat(ApiTemporalPolicy.fitsDateTime(LocalDateTime.of(2026, 4, 10, 12, 0, 0, 123_456_000)))
                .isTrue();
        assertThat(ApiTemporalPolicy.fitsDateTime(LocalDateTime.of(2026, 4, 10, 12, 0, 0, 500)))
                .isFalse();
        assertThat(ApiTemporalPolicy.fitsDateTime(LocalDateTime.of(999, 12, 31, 23, 59)))
                .isFalse();
        assertThat(ApiTemporalPolicy.endOfDay(LocalDate.of(2026, 4, 10)))
                .isEqualTo(LocalDateTime.of(2026, 4, 10, 23, 59, 59, 999_999_000));
    }
}
