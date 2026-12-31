package com.unipie.backend.calendar.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import tools.jackson.databind.annotation.JsonDeserialize;

public record CreateEventRequest(
        @NotBlank @Size(max = 100) String title,
        String description,
        @Size(max = 255) String location,

        @JsonDeserialize(using = CalendarDateTimeDeserializer.class)
        LocalDateTime startAt,

        @JsonDeserialize(using = CalendarDateTimeDeserializer.class)
        LocalDateTime endAt) {}
