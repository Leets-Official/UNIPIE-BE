package com.unipie.backend.calendar.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public record CreateEventRequest(
        @NotBlank @Size(max = 100) String title,
        String description,
        @Size(max = 255) String location,
        LocalDateTime startAt,
        LocalDateTime endAt) {}
