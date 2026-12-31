package com.unipie.backend.calendar.dto;

import com.unipie.backend.config.TimeConfig;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;

public class CalendarDateTimeDeserializer extends ValueDeserializer<LocalDateTime> {

    @Override
    public LocalDateTime deserialize(JsonParser parser, DeserializationContext context) {
        if (parser.currentToken() == JsonToken.VALUE_STRING) {
            try {
                var parsed = DateTimeFormatter.ISO_DATE_TIME.parseBest(
                        parser.getString(), OffsetDateTime::from, LocalDateTime::from);
                if (parsed instanceof OffsetDateTime offsetTime) {
                    return offsetTime
                            .withOffsetSameInstant(TimeConfig.API_OFFSET)
                            .toLocalDateTime();
                }
                return LocalDateTime.from(parsed);
            } catch (DateTimeParseException exception) {
                return context.reportInputMismatch(LocalDateTime.class, "달력 시각은 ISO 8601 문자열이어야 합니다.");
            }
        }
        return context.reportInputMismatch(LocalDateTime.class, "달력 시각은 ISO 8601 문자열이어야 합니다.");
    }
}
