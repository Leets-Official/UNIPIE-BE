package com.unipie.backend.error;

import com.unipie.backend.error.ApiResponse.FieldIssue;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestValueException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class ApiExceptionHandler {
    private static final Logger LOGGER = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiResponse<Void>> handleBusinessError(ApiException exception) {
        ApiError error = exception.getError();
        if (error.getStatus() >= HttpStatus.INTERNAL_SERVER_ERROR.value()) {
            LOGGER.error("서버 오류 응답 처리: code={}, status={}", error.name(), error.getStatus(), exception);
        } else {
            LOGGER.warn("비즈니스 오류 처리: code={}, status={}", error.name(), error.getStatus());
        }
        return response(error);
    }

    @ExceptionHandler({
        HttpMessageNotReadableException.class,
        MissingRequestValueException.class,
        MethodArgumentTypeMismatchException.class,
        HandlerMethodValidationException.class
    })
    public ResponseEntity<ApiResponse<Void>> handleInvalidRequest() {
        return response(ApiError.INVALID_INPUT_VALUE);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleInvalidFields(MethodArgumentNotValidException exception) {
        var fields = exception.getBindingResult().getFieldErrors().stream()
                .map(field -> new FieldIssue(field.getField(), "필드 값이 올바르지 않습니다."))
                .distinct()
                .toList();
        var error = ApiError.INVALID_INPUT_VALUE;
        return ResponseEntity.status(error.getStatus()).body(ApiResponse.failure(error, fields));
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<ApiResponse<Void>> handleDataAccessError(DataAccessException exception) {
        LOGGER.error("API 요청 처리 중 데이터 접근에 실패했습니다.", exception);
        return response(ApiError.INTERNAL_ERROR);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnexpectedError(Exception exception) throws Exception {
        if (exception instanceof ErrorResponse) {
            throw exception;
        }
        LOGGER.error("API 요청 처리 중 예기치 않은 오류가 발생했습니다.", exception);
        return response(ApiError.INTERNAL_ERROR);
    }

    private ResponseEntity<ApiResponse<Void>> response(ApiError error) {
        return ResponseEntity.status(error.getStatus()).body(ApiResponse.failure(error));
    }
}
