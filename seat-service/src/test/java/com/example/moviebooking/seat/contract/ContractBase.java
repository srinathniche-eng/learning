package com.example.moviebooking.seat.contract;

import com.example.moviebooking.seat.domain.LockStatus;
import com.example.moviebooking.seat.domain.SeatLock;
import com.example.moviebooking.seat.service.SeatInventoryService;
import io.restassured.module.mockmvc.RestAssuredMockMvc;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;

/**
 * Base class for the generated seat provider verification tests. The inventory
 * service is mocked so the stateful lock/confirm endpoints have deterministic
 * responses; the contracts still exercise the real controller and serialization.
 */
@SpringBootTest
@AutoConfigureMockMvc
abstract class ContractBase {

    private static final String LOCK_ID = "11111111-1111-1111-1111-111111111111";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private SeatInventoryService inventory;

    @BeforeEach
    void setup() {
        Instant expiresAt = Instant.parse("2026-01-01T00:02:00Z");

        SeatLock active = new SeatLock(LOCK_ID, 1L, List.of("A1", "A2"), "holder-1", expiresAt);
        when(inventory.lockSeats(anyLong(), anyList(), anyString())).thenReturn(active);

        SeatLock confirmed = new SeatLock(LOCK_ID, 1L, List.of("A1", "A2"), "holder-1", expiresAt);
        confirmed.setStatus(LockStatus.CONFIRMED);
        when(inventory.confirm(anyString())).thenReturn(confirmed);

        RestAssuredMockMvc.mockMvc(mockMvc);
    }
}
