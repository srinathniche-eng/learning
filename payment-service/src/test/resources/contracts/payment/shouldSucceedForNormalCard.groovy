package contracts.payment

import org.springframework.cloud.contract.spec.Contract

Contract.make {
    description "A charge with a normal card succeeds and returns a SUCCEEDED payment"
    request {
        method POST()
        url "/api/payments"
        headers {
            contentType applicationJson()
            header("Idempotency-Key", $(consumer(regex('.+')), producer('idem-success-1')))
        }
        body(
                bookingId: $(consumer(regex('.+')), producer('bkg-1')),
                amount: $(consumer(regex('[0-9]+(\\.[0-9]+)?')), producer(25.00)),
                currency: "USD",
                cardNumber: "4111111111111111",
                forceDecline: false
        )
    }
    response {
        status CREATED()
        headers { contentType applicationJson() }
        body(
                id: $(consumer('pay_stub_success'), producer(regex('pay_.+'))),
                bookingId: $(consumer('bkg-1'), producer(regex('.+'))),
                amount: $(consumer(25.00), producer(regex('[0-9]+(\\.[0-9]+)?'))),
                currency: "USD",
                status: "SUCCEEDED",
                createdAt: $(consumer('2026-01-01T00:00:00Z'), producer(regex('.+')))
        )
    }
}
