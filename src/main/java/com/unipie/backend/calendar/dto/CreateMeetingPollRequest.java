package com.unipie.backend.calendar.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import tools.jackson.databind.annotation.JsonDeserialize;

public record CreateMeetingPollRequest(
        @NotNull @Size(min = 1, max = 31) List<@NotNull LocalDate> candidateDates,

        @NotNull @Pattern(regexp = "(?:[01][0-9]|2[0-3]):[0-5][0-9]")
        String dayStartTime,

        @NotNull @Pattern(regexp = "(?:[01][0-9]|2[0-3]):[0-5][0-9]")
        String dayEndTime,

        @NotNull @JsonDeserialize(using = CalendarDateTimeDeserializer.class)
        LocalDateTime deadlineAt,

        @NotNull @Positive Integer durationMinutes) {}
