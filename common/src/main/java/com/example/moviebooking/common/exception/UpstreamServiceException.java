package com.example.moviebooking.common.exception;

import com.example.moviebooking.common.error.ErrorCode;
import org.springframework.http.HttpStatus;

/**
 * Raised when a downstream/upstream service call fails in a way that is not the
 * client's fault (timeout, connection error, 5xx). Surfaced as 503 so callers
 * can distinguish transient infrastructure problems from business rejections.
 *
 * <p>Critically, the original cause is always preserved so nothing is silently
 * swallowed as the failure propagates back through the call chain.
 */
public class UpstreamServiceException extends ApiException {

    private final transient String service;

    public UpstreamServiceException(String service, String message, Throwable cause) {
        super(HttpStatus.SERVICE_UNAVAILABLE, ErrorCode.UPSTREAM_UNAVAILABLE,
                "Call to '%s' failed: %s".formatted(service, message), cause);
        this.service = service;
    }

    public String getService() {
        return service;
    }
}
