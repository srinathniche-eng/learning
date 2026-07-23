package com.example.moviebooking.booking.service;

import com.example.moviebooking.booking.client.MovieClient;
import com.example.moviebooking.booking.client.PaymentClient;
import com.example.moviebooking.booking.client.SeatClient;
import com.example.moviebooking.booking.domain.Booking;
import com.example.moviebooking.booking.domain.BookingStatus;
import com.example.moviebooking.common.exception.ConflictException;
import com.example.moviebooking.common.error.ErrorCode;
import com.example.moviebooking.common.exception.PaymentDeclinedException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BookingServiceTest {

    private MovieClient movieClient;
    private SeatClient seatClient;
    private PaymentClient paymentClient;
    private BookingService service;

    private static final long SHOW_ID = 10L;
    private static final List<String> SEATS = List.of("A1", "A2");

    @BeforeEach
    void setUp() {
        movieClient = mock(MovieClient.class);
        seatClient = mock(SeatClient.class);
        paymentClient = mock(PaymentClient.class);
        service = new BookingService(movieClient, seatClient, paymentClient);

        when(movieClient.getShow(SHOW_ID)).thenReturn(new MovieClient.ShowView(
                SHOW_ID, 1L, "Screen 1", Instant.now(), 100, new BigDecimal("10.00")));
        when(seatClient.lockSeats(eq(SHOW_ID), any(), anyString())).thenReturn(new SeatClient.LockView(
                "lock-1", SHOW_ID, SEATS, "holder", "ACTIVE", Instant.now().plusSeconds(120)));
    }

    @Test
    void confirmsBookingOnHappyPath() {
        when(paymentClient.charge(anyString(), any(), anyString(), anyString(), anyBoolean(), anyString()))
                .thenReturn(payment("pay-1", "SUCCEEDED"));

        Booking booking = service.createBooking(SHOW_ID, SEATS, "holder", "USD", "4111111111111111",
                false);

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(booking.getAmount()).isEqualByComparingTo("20.00");
        verify(seatClient).confirm("lock-1");
        verify(seatClient, never()).release(anyString());
        verify(paymentClient, never()).refund(anyString());
    }

    @Test
    void releasesLockAndPropagatesWhenPaymentDeclined() {
        when(paymentClient.charge(anyString(), any(), anyString(), anyString(), anyBoolean(), anyString()))
                .thenThrow(new PaymentDeclinedException("declined"));

        assertThatThrownBy(() -> service.createBooking(SHOW_ID, SEATS, "holder", "USD",
                "4000000000000000", true))
                .isInstanceOf(PaymentDeclinedException.class);

        // Compensation: the seat lock must be released, and no refund is issued
        // because the charge never succeeded.
        verify(seatClient).release("lock-1");
        verify(seatClient, never()).confirm(anyString());
        verify(paymentClient, never()).refund(anyString());
    }

    @Test
    void refundsAndReleasesWhenConfirmFailsAfterPayment() {
        when(paymentClient.charge(anyString(), any(), anyString(), anyString(), anyBoolean(), anyString()))
                .thenReturn(payment("pay-1", "SUCCEEDED"));
        when(seatClient.confirm("lock-1"))
                .thenThrow(new ConflictException(ErrorCode.LOCK_EXPIRED, "lock expired"));

        assertThatThrownBy(() -> service.createBooking(SHOW_ID, SEATS, "holder", "USD",
                "4111111111111111", false))
                .isInstanceOf(ConflictException.class);

        // Compensation: refund the successful charge AND release the lock.
        verify(paymentClient).refund("pay-1");
        verify(seatClient).release("lock-1");
    }

    @Test
    void doesNotChargeWhenSeatLockUnavailable() {
        when(seatClient.lockSeats(eq(SHOW_ID), any(), anyString()))
                .thenThrow(new ConflictException(ErrorCode.SEAT_UNAVAILABLE, "seats taken"));

        assertThatThrownBy(() -> service.createBooking(SHOW_ID, SEATS, "holder", "USD",
                "4111111111111111", false))
                .isInstanceOf(ConflictException.class);

        verify(paymentClient, never()).charge(anyString(), any(), anyString(), anyString(),
                anyBoolean(), anyString());
        verify(seatClient, never()).release(anyString());
    }

    private PaymentClient.PaymentView payment(String id, String status) {
        return new PaymentClient.PaymentView(id, "bkg", new BigDecimal("20.00"), "USD", status,
                Instant.now());
    }
}
