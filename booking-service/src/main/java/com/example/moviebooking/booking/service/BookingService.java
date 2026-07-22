package com.example.moviebooking.booking.service;

import com.example.moviebooking.booking.client.MovieClient;
import com.example.moviebooking.booking.client.PaymentClient;
import com.example.moviebooking.booking.client.SeatClient;
import com.example.moviebooking.booking.domain.Booking;
import com.example.moviebooking.booking.domain.BookingStatus;
import com.example.moviebooking.common.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Orchestrates a booking as a saga across the movie, seat and payment services.
 *
 * <p>Happy path: validate show -> lock seats -> charge payment -> confirm lock.
 * Each step after the seat lock has a compensating action, and the orchestrator
 * always runs compensation before re-throwing so a partial failure never leaves
 * seats or money stranded. Crucially, the original failure is always propagated
 * to the caller — compensation errors are logged but never mask it.
 */
@Service
public class BookingService {

    private static final Logger log = LoggerFactory.getLogger(BookingService.class);

    private final MovieClient movieClient;
    private final SeatClient seatClient;
    private final PaymentClient paymentClient;
    private final Map<String, Booking> bookings = new ConcurrentHashMap<>();
    private final Clock clock = Clock.systemUTC();

    public BookingService(MovieClient movieClient, SeatClient seatClient, PaymentClient paymentClient) {
        this.movieClient = movieClient;
        this.seatClient = seatClient;
        this.paymentClient = paymentClient;
    }

    public Booking createBooking(long showId, List<String> seatIds, String holderId, String currency,
                                 String cardNumber, boolean forceDecline) {
        String bookingId = "bkg_" + UUID.randomUUID();
        Booking booking = new Booking(bookingId, showId, seatIds, holderId, currency, clock.instant());
        bookings.put(bookingId, booking);

        // Step 1: validate the show exists. A failure here happens before any
        // resource is reserved, so there is nothing to compensate.
        MovieClient.ShowView show = movieClient.getShow(showId);

        // Step 2: reserve the seats. If this throws, again nothing to undo.
        SeatClient.LockView lock = seatClient.lockSeats(showId, seatIds, holderId);
        booking.setLockId(lock.lockId());

        BigDecimal amount = show.basePrice().multiply(BigDecimal.valueOf(seatIds.size()));
        booking.setAmount(amount);

        // Step 3: charge. On any failure we must release the seat lock.
        PaymentClient.PaymentView payment;
        try {
            payment = paymentClient.charge(bookingId, amount, currency, cardNumber, forceDecline,
                    bookingId);
            booking.setPaymentId(payment.id());
        } catch (RuntimeException paymentError) {
            releaseLockQuietly(lock.lockId());
            booking.setStatus(BookingStatus.PAYMENT_FAILED);
            booking.setFailureReason(paymentError.getMessage());
            log.warn("Booking {} failed at payment; released lock {}. Cause: {}",
                    bookingId, lock.lockId(), paymentError.getMessage());
            throw paymentError;
        }

        // Step 4: confirm the lock. If this fails after a successful charge we
        // must refund to avoid charging for seats we could not secure.
        try {
            seatClient.confirm(lock.lockId());
        } catch (RuntimeException confirmError) {
            refundQuietly(payment.id());
            releaseLockQuietly(lock.lockId());
            booking.setStatus(BookingStatus.FAILED);
            booking.setFailureReason(confirmError.getMessage());
            log.warn("Booking {} failed at confirm; refunded payment {} and released lock {}. Cause: {}",
                    bookingId, payment.id(), lock.lockId(), confirmError.getMessage());
            throw confirmError;
        }

        booking.setStatus(BookingStatus.CONFIRMED);
        log.info("Booking {} CONFIRMED: seats {} on show {} for {} {}",
                bookingId, seatIds, showId, currency, amount);
        return booking;
    }

    public Booking get(String bookingId) {
        Booking booking = bookings.get(bookingId);
        if (booking == null) {
            throw new ResourceNotFoundException("Booking", bookingId);
        }
        return booking;
    }

    private void releaseLockQuietly(String lockId) {
        // Compensation must not throw: swallowing here is deliberate and safe
        // because the failure is logged and the original error is still
        // propagated by the caller.
        try {
            seatClient.release(lockId);
        } catch (RuntimeException e) {
            log.error("Compensation failed: could not release seat lock {}", lockId, e);
        }
    }

    private void refundQuietly(String paymentId) {
        try {
            paymentClient.refund(paymentId);
        } catch (RuntimeException e) {
            log.error("Compensation failed: could not refund payment {}", paymentId, e);
        }
    }
}
