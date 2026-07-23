package com.example.moviebooking.booking.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public class Booking {

    private final String id;
    private final long showId;
    private final List<String> seatIds;
    private final String holderId;
    private final String currency;
    private final Instant createdAt;

    private BigDecimal amount;
    private BookingStatus status;
    private String lockId;
    private String paymentId;
    private String failureReason;

    public Booking(String id, long showId, List<String> seatIds, String holderId, String currency,
                   Instant createdAt) {
        this.id = id;
        this.showId = showId;
        this.seatIds = List.copyOf(seatIds);
        this.holderId = holderId;
        this.currency = currency;
        this.createdAt = createdAt;
        this.status = BookingStatus.PENDING;
    }

    public String getId() {
        return id;
    }

    public long getShowId() {
        return showId;
    }

    public List<String> getSeatIds() {
        return seatIds;
    }

    public String getHolderId() {
        return holderId;
    }

    public String getCurrency() {
        return currency;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public void setStatus(BookingStatus status) {
        this.status = status;
    }

    public String getLockId() {
        return lockId;
    }

    public void setLockId(String lockId) {
        this.lockId = lockId;
    }

    public String getPaymentId() {
        return paymentId;
    }

    public void setPaymentId(String paymentId) {
        this.paymentId = paymentId;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public void setFailureReason(String failureReason) {
        this.failureReason = failureReason;
    }
}
