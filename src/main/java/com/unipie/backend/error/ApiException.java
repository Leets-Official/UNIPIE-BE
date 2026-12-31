package com.unipie.backend.error;

public class ApiException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    private final ApiError error;

    public ApiException(ApiError error) {
        super(error.getMessage());
        this.error = error;
    }

    public ApiError getError() {
        return error;
    }
}
