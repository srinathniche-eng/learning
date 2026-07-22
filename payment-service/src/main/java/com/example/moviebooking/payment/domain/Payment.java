package com.example.moviebooking.payment.domain;

import java.math.BigDecimal;
import java.time.Instant;

public class Payment {

    private final String id;
    private final String bookingId;
    private final BigDecimal amount;
    private final String currency;
    private final String idempotencyKey;
    private final Instant createdAt;
    private PaymentStatus status;

    public Payment(String id, String bookingId, BigDecimal amount, String currency,
                   String idempotencyKey, PaymentStatus status, Instant createdAt) {
        this.id = id;
        this.bookingId = bookingId;
        this.amount = amount;
        this.currency = currency;
        this.idempotencyKey = idempotencyKey;
        this.status = status;
        this.createdAt = createdAt;
    }

    public String getId() {
        return id;
    }

    public String getBookingId() {
        return bookingId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public void setStatus(PaymentStatus status) {
        this.status = status;
    }
}
