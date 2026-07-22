package com.example.moviebooking.common.error;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.List;

/**
 * Standardized error payload returned by every service in the system.
 * A single shape across services makes client-side error handling uniform.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(
        Instant timestamp,
        int status,
        ErrorCode code,
        String message,
        String path,
        List<FieldViolation> violations) {

    public record FieldViolation(String field, String message) {
    }

    public static ApiError of(int status, ErrorCode code, String message, String path) {
        return new ApiError(Instant.now(), status, code, message, path, null);
    }

    public static ApiError of(int status, ErrorCode code, String message, String path,
                              List<FieldViolation> violations) {
        return new ApiError(Instant.now(), status, code, message, path,
                violations == null || violations.isEmpty() ? null : violations);
    }
}
