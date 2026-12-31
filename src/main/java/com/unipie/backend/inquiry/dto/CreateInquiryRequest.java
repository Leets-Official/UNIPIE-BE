package com.unipie.backend.inquiry.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.JsonNode;

public record CreateInquiryRequest(
        @NotBlank @Size(max = 100) String title,
        @NotBlank @Size(max = 5000) String message) {

    @JsonCreator
    public static CreateInquiryRequest fromJson(
            @JsonProperty("title") JsonNode title, @JsonProperty("message") JsonNode message) {
        return new CreateInquiryRequest(text(title), text(message));
    }

    private static String text(JsonNode field) {
        return field != null && field.isString() ? field.asString() : null;
    }
}
