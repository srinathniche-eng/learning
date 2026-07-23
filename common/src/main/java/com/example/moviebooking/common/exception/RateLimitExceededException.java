package com.example.moviebooking.common.exception;

import com.example.moviebooking.common.error.ErrorCode;
import org.springframework.http.HttpStatus;

/**
 * Thrown when a caller exceeds its allotted request rate. Maps to HTTP 429 so
 * clients can distinguish throttling from other conflicts and back off.
 */
public class RateLimitExceededException extends ApiException {

    public RateLimitExceededException(String message) {
        super(HttpStatus.TOO_MANY_REQUESTS, ErrorCode.RATE_LIMITED, message);
    }
}
