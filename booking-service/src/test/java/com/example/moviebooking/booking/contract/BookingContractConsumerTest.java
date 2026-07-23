package com.example.moviebooking.booking.contract;

import com.example.moviebooking.booking.domain.Booking;
import com.example.moviebooking.booking.domain.BookingStatus;
import com.example.moviebooking.booking.service.BookingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.contract.stubrunner.spring.AutoConfigureStubRunner;
import org.springframework.cloud.contract.stubrunner.spring.StubRunnerProperties;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Consumer-side contract test. Instead of hand-rolled WireMock, this boots the
 * real booking context against WireMock stubs generated from the movie, seat and
 * payment services' own contracts (resolved from the local Maven repo). It proves
 * the booking saga's happy path works against exactly the responses those
 * providers promised — so a breaking change on a provider fails this test.
 *
 * Requires the provider stub jars to be installed (run via {@code mvn clean install}).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@AutoConfigureStubRunner(
        stubsMode = StubRunnerProperties.StubsMode.LOCAL,
        ids = {
                "com.example.moviebooking:movie-service:+:stubs:8081",
                "com.example.moviebooking:seat-service:+:stubs:8082",
                "com.example.moviebooking:payment-service:+:stubs:8084"
        })
class BookingContractConsumerTest {

    @Autowired
    private BookingService bookingService;

    @Test
    void confirmsBookingAgainstProviderContracts() {
        Booking booking = bookingService.createBooking(
                1L,
                List.of("A1", "A2"),
                "holder-1",
                "USD",
                "4111111111111111",
                false);

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(booking.getPaymentId()).isNotBlank();
        assertThat(booking.getLockId()).isNotBlank();
        // basePrice 12.50 (movie contract) x 2 seats = 25.00
        assertThat(booking.getAmount()).isEqualByComparingTo("25.00");
    }
}
