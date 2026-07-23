package com.example.moviebooking.seat.api.dto;

import com.example.moviebooking.seat.domain.LockStatus;
import com.example.moviebooking.seat.domain.SeatLock;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.time.Instant;
import java.util.List;

public final class SeatDtos {

    private SeatDtos() {
    }

    public record InitInventoryRequest(@NotEmpty List<@NotBlank String> seatIds) {
    }

    public record LockRequest(
            @NotEmpty List<@NotBlank String> seatIds,
            @NotBlank String holderId) {
    }

    public record LockResponse(
            String lockId,
            long showId,
            List<String> seatIds,
            String holderId,
            LockStatus status,
            Instant expiresAt) {
        public static LockResponse from(SeatLock lock) {
            return new LockResponse(lock.getLockId(), lock.getShowId(), lock.getSeatIds(),
                    lock.getHolderId(), lock.getStatus(), lock.getExpiresAt());
        }
    }
}
