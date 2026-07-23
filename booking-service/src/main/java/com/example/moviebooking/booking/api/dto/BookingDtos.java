package com.example.moviebooking.booking.api.dto;

import com.example.moviebooking.booking.domain.Booking;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class BookingDtos {

    private BookingDtos() {
    }

    public record CreateBookingRequest(
            @Positive long showId,
            @NotEmpty List<@NotBlank String> seatIds,
            @NotBlank String holderId,
            @NotBlank String currency,
            @NotBlank String cardNumber,
            boolean forceDecline) {
    }

    public record BookingResponse(
            String id,
            long showId,
            List<String> seatIds,
            String holderId,
            BigDecimal amount,
            String currency,
            String status,
            String paymentId,
            String lockId,
            String failureReason,
            Instant createdAt) {
        public static BookingResponse from(Booking b) {
            return new BookingResponse(b.getId(), b.getShowId(), b.getSeatIds(), b.getHolderId(),
                    b.getAmount(), b.getCurrency(), b.getStatus().name(), b.getPaymentId(),
                    b.getLockId(), b.getFailureReason(), b.getCreatedAt());
        }
    }
}
