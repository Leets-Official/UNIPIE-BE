package com.unipie.backend.calendar.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

public record AvailabilityVoteRequest(
        @NotNull @Size(max = 2976) List<@NotNull @Positive Long> timeSlotIds) {}
