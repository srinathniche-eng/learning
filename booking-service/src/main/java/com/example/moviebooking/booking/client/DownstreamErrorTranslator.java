package com.example.moviebooking.booking.client;

import com.example.moviebooking.common.error.ApiError;
import com.example.moviebooking.common.error.ErrorCode;
import com.example.moviebooking.common.exception.ApiException;
import com.example.moviebooking.common.exception.BadRequestException;
import com.example.moviebooking.common.exception.ConflictException;
import com.example.moviebooking.common.exception.PaymentDeclinedException;
import com.example.moviebooking.common.exception.ResourceNotFoundException;
import com.example.moviebooking.common.exception.UpstreamServiceException;
import org.springframework.http.HttpStatusCode;

/**
 * Translates a downstream service's {@link ApiError} back into the equivalent
 * local {@link ApiException}, preserving the original {@link ErrorCode} and
 * message. This is what keeps errors propagating faithfully across service
 * boundaries instead of collapsing into an opaque 500.
 */
final class DownstreamErrorTranslator {

    private DownstreamErrorTranslator() {
    }

    static ApiException translate(String service, HttpStatusCode status, ApiError body) {
        if (body != null && body.code() != null) {
            return fromCode(service, body.code(), body.message());
        }
        return fromStatus(service, status,
                body != null ? body.message() : "downstream call failed");
    }

    private static ApiException fromCode(String service, ErrorCode code, String message) {
        return switch (code) {
            case PAYMENT_DECLINED -> new PaymentDeclinedException(message);
            case RESOURCE_NOT_FOUND -> new ResourceNotFoundException(message);
            case SEAT_UNAVAILABLE, LOCK_EXPIRED, LOCK_NOT_FOUND, CONFLICT, IDEMPOTENCY_CONFLICT ->
                    new ConflictException(code, message);
            case VALIDATION_FAILED -> new BadRequestException(message);
            case UPSTREAM_UNAVAILABLE, INTERNAL_ERROR, RATE_LIMITED ->
                    new UpstreamServiceException(service, message, null);
        };
    }

    private static ApiException fromStatus(String service, HttpStatusCode status, String message) {
        if (status.is5xxServerError()) {
            return new UpstreamServiceException(service, message, null);
        }
        if (status.value() == 404) {
            return new ResourceNotFoundException(message);
        }
        if (status.value() == 409) {
            return new ConflictException(message);
        }
        return new BadRequestException(message);
    }
}
