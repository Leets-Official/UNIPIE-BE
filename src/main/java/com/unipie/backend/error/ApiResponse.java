package com.unipie.backend.error;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

public record ApiResponse<T>(
        boolean success,
        String code,
        String message,
        T data,
        @JsonInclude(JsonInclude.Include.NON_EMPTY) List<FieldIssue> errors) {
    public record FieldIssue(String field, String reason) {}

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, "SUCCESS", "요청이 성공적으로 처리되었습니다.", data, List.of());
    }

    public static <T> ApiResponse<T> created(T data) {
        return new ApiResponse<>(true, "RESOURCE_CREATED", "리소스가 생성되었습니다.", data, List.of());
    }

    public static ApiResponse<Void> failure(ApiError error) {
        return failure(error, List.of());
    }

    public static ApiResponse<Void> failure(ApiError error, List<FieldIssue> fields) {
        return new ApiResponse<>(false, error.name(), error.getMessage(), null, fields);
    }
}
