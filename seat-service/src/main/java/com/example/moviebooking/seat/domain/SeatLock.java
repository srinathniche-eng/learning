package com.example.moviebooking.seat.domain;

import java.time.Instant;
import java.util.List;

/**
 * A hold placed on a set of seats for a single show. Immutable except for the
 * {@link LockStatus}, which transitions ACTIVE -> CONFIRMED / RELEASED / EXPIRED.
 * All state transitions happen under the owning show's lock in
 * {@code SeatInventoryService}, so this type carries no synchronization itself.
 */
public class SeatLock {

    private final String lockId;
    private final long showId;
    private final List<String> seatIds;
    private final String holderId;
    private final Instant expiresAt;
    private LockStatus status;

    public SeatLock(String lockId, long showId, List<String> seatIds, String holderId,
                    Instant expiresAt) {
        this.lockId = lockId;
        this.showId = showId;
        this.seatIds = List.copyOf(seatIds);
        this.holderId = holderId;
        this.expiresAt = expiresAt;
        this.status = LockStatus.ACTIVE;
    }

    public boolean isExpired(Instant now) {
        return status == LockStatus.ACTIVE && now.isAfter(expiresAt);
    }

    public String getLockId() {
        return lockId;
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

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public LockStatus getStatus() {
        return status;
    }

    public void setStatus(LockStatus status) {
        this.status = status;
    }
}
