package com.example.moviebooking.common.exception;

import com.example.moviebooking.common.error.ErrorCode;
import org.springframework.http.HttpStatus;

/**
 * Base type for all deliberately-thrown, client-facing errors.
 * Carries both the HTTP status and a stable {@link ErrorCode} so the
 * global handler can translate it into a consistent {@code ApiError}
 * without any per-exception mapping logic.
 */
public abstract class ApiException extends RuntimeException {

    private final transient HttpStatus status;
    private final transient ErrorCode code;

    protected ApiException(HttpStatus status, ErrorCode code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    protected ApiException(HttpStatus status, ErrorCode code, String message, Throwable cause) {
        super(message, cause);
        this.status = status;
        this.code = code;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public ErrorCode getCode() {
        return code;
    }
}
