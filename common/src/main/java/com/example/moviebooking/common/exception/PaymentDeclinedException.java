package com.example.moviebooking.common.exception;

import com.example.moviebooking.common.error.ErrorCode;
import org.springframework.http.HttpStatus;

/**
 * Thrown when a payment is deliberately declined (business failure, not an
 * infrastructure error). Distinct from {@link UpstreamServiceException} so the
 * booking saga can decide whether to compensate-and-fail versus retry.
 */
public class PaymentDeclinedException extends ApiException {

    public PaymentDeclinedException(String message) {
        super(HttpStatus.PAYMENT_REQUIRED, ErrorCode.PAYMENT_DECLINED, message);
    }
}
