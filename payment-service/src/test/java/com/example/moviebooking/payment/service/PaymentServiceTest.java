package com.example.moviebooking.payment.service;

import com.example.moviebooking.common.exception.ConflictException;
import com.example.moviebooking.common.exception.PaymentDeclinedException;
import com.example.moviebooking.payment.domain.Payment;
import com.example.moviebooking.payment.domain.PaymentStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PaymentServiceTest {

    private final PaymentService service = new PaymentService();

    @Test
    void chargeSucceedsForNormalCard() {
        Payment p = service.charge("bkg-1", new BigDecimal("20.00"), "USD", "4111111111111111",
                false, null);
        assertThat(p.getStatus()).isEqualTo(PaymentStatus.SUCCEEDED);
    }

    @Test
    void chargeDeclinedForDeclineCard() {
        assertThatThrownBy(() -> service.charge("bkg-2", new BigDecimal("20.00"), "USD",
                "4000000000000000", false, null))
                .isInstanceOf(PaymentDeclinedException.class);
    }

    @Test
    void chargeDeclinedWhenForced() {
        assertThatThrownBy(() -> service.charge("bkg-3", new BigDecimal("20.00"), "USD",
                "4111111111111111", true, null))
                .isInstanceOf(PaymentDeclinedException.class);
    }

    @Test
    void idempotentReplayReturnsSamePaymentWithoutDoubleCharge() {
        Payment first = service.charge("bkg-4", new BigDecimal("20.00"), "USD", "4111111111111111",
                false, "key-1");
        Payment replay = service.charge("bkg-4", new BigDecimal("20.00"), "USD", "4111111111111111",
                false, "key-1");
        assertThat(replay.getId()).isEqualTo(first.getId());
    }

    @Test
    void reusedIdempotencyKeyWithDifferentRequestConflicts() {
        service.charge("bkg-5", new BigDecimal("20.00"), "USD", "4111111111111111", false, "key-2");
        assertThatThrownBy(() -> service.charge("bkg-DIFFERENT", new BigDecimal("99.00"), "USD",
                "4111111111111111", false, "key-2"))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void refundSucceededPaymentIsIdempotent() {
        Payment p = service.charge("bkg-6", new BigDecimal("20.00"), "USD", "4111111111111111",
                false, null);
        Payment refunded = service.refund(p.getId());
        assertThat(refunded.getStatus()).isEqualTo(PaymentStatus.REFUNDED);
        // Second refund is a no-op, not an error.
        assertThat(service.refund(p.getId()).getStatus()).isEqualTo(PaymentStatus.REFUNDED);
    }
}
