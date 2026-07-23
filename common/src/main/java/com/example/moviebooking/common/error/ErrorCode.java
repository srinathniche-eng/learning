package com.example.moviebooking.common.error;

/**
 * Stable, machine-readable error codes returned to API clients.
 * Keeping these decoupled from HTTP status lets clients branch on intent
 * without parsing human-readable messages.
 */
public enum ErrorCode {
    VALIDATION_FAILED,
    RESOURCE_NOT_FOUND,
    CONFLICT,
    SEAT_UNAVAILABLE,
    LOCK_EXPIRED,
    LOCK_NOT_FOUND,
    PAYMENT_DECLINED,
    UPSTREAM_UNAVAILABLE,
    IDEMPOTENCY_CONFLICT,
    RATE_LIMITED,
    INTERNAL_ERROR
}
