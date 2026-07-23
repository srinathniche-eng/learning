package com.example.moviebooking.seat.api;

import com.example.moviebooking.seat.api.dto.SeatDtos.InitInventoryRequest;
import com.example.moviebooking.seat.api.dto.SeatDtos.LockRequest;
import com.example.moviebooking.seat.api.dto.SeatDtos.LockResponse;
import com.example.moviebooking.seat.domain.SeatStatus;
import com.example.moviebooking.seat.service.SeatInventoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class SeatController {

    private final SeatInventoryService inventory;

    public SeatController(SeatInventoryService inventory) {
        this.inventory = inventory;
    }

    @PostMapping("/api/shows/{showId}/seats/init")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, SeatStatus> init(@PathVariable long showId,
                                        @Valid @RequestBody InitInventoryRequest request) {
        inventory.initialize(showId, request.seatIds());
        return inventory.seatMap(showId);
    }

    @GetMapping("/api/shows/{showId}/seats")
    public Map<String, SeatStatus> seatMap(@PathVariable long showId) {
        return inventory.seatMap(showId);
    }

    @PostMapping("/api/shows/{showId}/locks")
    @ResponseStatus(HttpStatus.CREATED)
    public LockResponse lock(@PathVariable long showId, @Valid @RequestBody LockRequest request) {
        return LockResponse.from(inventory.lockSeats(showId, request.seatIds(), request.holderId()));
    }

    @GetMapping("/api/locks/{lockId}")
    public LockResponse getLock(@PathVariable String lockId) {
        return LockResponse.from(inventory.getLock(lockId));
    }

    @PostMapping("/api/locks/{lockId}/confirm")
    public LockResponse confirm(@PathVariable String lockId) {
        return LockResponse.from(inventory.confirm(lockId));
    }

    @PostMapping("/api/locks/{lockId}/release")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void release(@PathVariable String lockId) {
        inventory.release(lockId);
    }
}
