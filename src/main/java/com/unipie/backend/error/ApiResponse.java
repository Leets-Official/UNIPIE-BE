package com.unipie.backend.error;

public record ApiResponse<T>(boolean success, String code, String message, T data) {
    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, "SUCCESS", "요청이 성공적으로 처리되었습니다.", data);
    }

    public static <T> ApiResponse<T> created(T data) {
        return new ApiResponse<>(true, "RESOURCE_CREATED", "리소스가 생성되었습니다.", data);
    }

    public static ApiResponse<Void> failure(ApiError error) {
        return new ApiResponse<>(false, error.name(), error.getMessage(), null);
    }
}
