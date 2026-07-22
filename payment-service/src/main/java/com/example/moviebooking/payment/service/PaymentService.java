package com.example.moviebooking.payment.service;

import com.example.moviebooking.common.error.ErrorCode;
import com.example.moviebooking.common.exception.ConflictException;
import com.example.moviebooking.common.exception.PaymentDeclinedException;
import com.example.moviebooking.common.exception.ResourceNotFoundException;
import com.example.moviebooking.payment.domain.Payment;
import com.example.moviebooking.payment.domain.PaymentStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Simulated payment gateway. Deterministic so the booking saga can be exercised
 * end-to-end: a card number ending in {@code 0000} (or {@code forceDecline})
 * is always declined.
 */
@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);
    private static final String DECLINE_SUFFIX = "0000";

    private final Map<String, Payment> payments = new ConcurrentHashMap<>();
    private final Map<String, String> idempotencyIndex = new ConcurrentHashMap<>();
    private final Clock clock = Clock.systemUTC();

    public Payment charge(String bookingId, BigDecimal amount, String currency, String cardNumber,
                          boolean forceDecline, String idempotencyKey) {
        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            Payment replay = replayIfPresent(idempotencyKey, bookingId, amount);
            if (replay != null) {
                return replay;
            }
        }

        boolean declined = forceDecline || cardNumber.endsWith(DECLINE_SUFFIX);
        String id = "pay_" + UUID.randomUUID();
        Payment payment = new Payment(id, bookingId, amount, currency, idempotencyKey,
                declined ? PaymentStatus.DECLINED : PaymentStatus.SUCCEEDED, clock.instant());
        payments.put(id, payment);
        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            idempotencyIndex.put(idempotencyKey, id);
        }

        if (declined) {
            // A decline is a legitimate business outcome, not an error we hide:
            // it is recorded, logged, and surfaced to the caller as a 402 so the
            // booking saga can trigger compensation.
            log.info("Payment {} for booking {} DECLINED (amount {})", id, bookingId, amount);
            throw new PaymentDeclinedException(
                    "Payment declined for booking " + bookingId);
        }
        log.info("Payment {} for booking {} SUCCEEDED (amount {})", id, bookingId, amount);
        return payment;
    }

    public Payment refund(String paymentId) {
        Payment payment = payments.get(paymentId);
        if (payment == null) {
            throw new ResourceNotFoundException("Payment", paymentId);
        }
        if (payment.getStatus() == PaymentStatus.REFUNDED) {
            return payment;
        }
        if (payment.getStatus() != PaymentStatus.SUCCEEDED) {
            throw new ConflictException(
                    "Only a succeeded payment can be refunded; " + paymentId + " is "
                            + payment.getStatus());
        }
        payment.setStatus(PaymentStatus.REFUNDED);
        log.info("Payment {} REFUNDED", paymentId);
        return payment;
    }

    public Payment get(String paymentId) {
        Payment payment = payments.get(paymentId);
        if (payment == null) {
            throw new ResourceNotFoundException("Payment", paymentId);
        }
        return payment;
    }

    private Payment replayIfPresent(String idempotencyKey, String bookingId, BigDecimal amount) {
        String existingId = idempotencyIndex.get(idempotencyKey);
        if (existingId == null) {
            return null;
        }
        Payment existing = payments.get(existingId);
        if (existing == null) {
            return null;
        }
        boolean sameRequest = existing.getBookingId().equals(bookingId)
                && existing.getAmount().compareTo(amount) == 0;
        if (!sameRequest) {
            throw new ConflictException(ErrorCode.IDEMPOTENCY_CONFLICT,
                    "Idempotency key '%s' was already used for a different request"
                            .formatted(idempotencyKey));
        }
        if (existing.getStatus() == PaymentStatus.DECLINED) {
            // Replaying a previously-declined charge must reproduce the decline,
            // not silently succeed.
            throw new PaymentDeclinedException(
                    "Payment previously declined for booking " + bookingId);
        }
        log.info("Idempotent replay of payment {} for key {}", existingId, idempotencyKey);
        return existing;
    }
}
