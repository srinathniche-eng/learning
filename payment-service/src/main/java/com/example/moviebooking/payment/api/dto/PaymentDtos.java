package com.example.moviebooking.payment.api.dto;

import com.example.moviebooking.payment.domain.Payment;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.Instant;

public final class PaymentDtos {

    private PaymentDtos() {
    }

    public record ChargeRequest(
            @NotBlank String bookingId,
            @NotNull @Positive BigDecimal amount,
            @NotBlank String currency,
            @NotBlank String cardNumber,
            boolean forceDecline) {
    }

    public record PaymentResponse(
            String id,
            String bookingId,
            BigDecimal amount,
            String currency,
            String status,
            Instant createdAt) {
        public static PaymentResponse from(Payment p) {
            return new PaymentResponse(p.getId(), p.getBookingId(), p.getAmount(), p.getCurrency(),
                    p.getStatus().name(), p.getCreatedAt());
        }
    }
}
