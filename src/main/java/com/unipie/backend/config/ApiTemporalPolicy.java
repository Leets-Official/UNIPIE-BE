package com.unipie.backend.config;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

public final class ApiTemporalPolicy {
    public static final ZoneId API_ZONE = ZoneId.of("Asia/Seoul");
    public static final ZoneOffset API_OFFSET = ZoneOffset.ofHours(9);

    private static final int MIN_DB_YEAR = 1000;
    private static final int MAX_DB_YEAR = 9999;
    private static final int MICROSECOND_NANOS = 1_000;

    private ApiTemporalPolicy() {}

    public static OffsetDateTime toApiOffset(LocalDateTime value) {
        return value.atOffset(API_OFFSET);
    }

    public static LocalDateTime parseApiDateTime(String text) {
        var parsed = DateTimeFormatter.ISO_DATE_TIME.parseBest(text, OffsetDateTime::from, LocalDateTime::from);
        if (parsed instanceof OffsetDateTime offsetTime) {
            return offsetTime.withOffsetSameInstant(API_OFFSET).toLocalDateTime();
        }
        return LocalDateTime.from(parsed);
    }

    public static boolean fitsDate(LocalDate value) {
        return value != null && value.getYear() >= MIN_DB_YEAR && value.getYear() <= MAX_DB_YEAR;
    }

    public static boolean fitsDateTime(LocalDateTime value) {
        return value != null
                && value.getYear() >= MIN_DB_YEAR
                && value.getYear() <= MAX_DB_YEAR
                && value.getNano() % MICROSECOND_NANOS == 0;
    }

    public static LocalDateTime endOfDay(LocalDate date) {
        return date.atTime(23, 59, 59, 999_999_000);
    }
}
