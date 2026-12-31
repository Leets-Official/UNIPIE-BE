package com.unipie.backend.calendar.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ConfirmMeetingPollRequest(@NotNull @Positive Long startTimeSlotId) {}
