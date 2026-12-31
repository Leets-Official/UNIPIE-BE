package com.unipie.backend.calendar.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class CalendarRequest {
    private CalendarRequest() {}

    public record CreateEvent(
            @NotBlank @Size(max = 100) String title,
            String description,
            @Size(max = 255) String location,
            LocalDateTime startAt,
            LocalDateTime endAt) {}

    public record CreatePoll(
            @NotNull @Size(min = 1, max = 31) List<@NotNull LocalDate> candidateDates,

            @NotNull @Pattern(regexp = "(?:[01][0-9]|2[0-3]):[0-5][0-9]")
            String dayStartTime,

            @NotNull @Pattern(regexp = "(?:[01][0-9]|2[0-3]):[0-5][0-9]")
            String dayEndTime,

            @NotNull LocalDateTime deadlineAt,
            @NotNull @Positive Integer durationMinutes) {}

    public record Vote(@NotNull @Size(max = 2976) List<@NotNull @Positive Long> timeSlotIds) {}

    public record Confirm(@NotNull @Positive Long startTimeSlotId) {}
}
