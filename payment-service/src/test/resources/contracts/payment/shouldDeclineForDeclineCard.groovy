package contracts.payment

import org.springframework.cloud.contract.spec.Contract

Contract.make {
    description "A charge with a decline card (ending 0000) is declined with a 402 and PAYMENT_DECLINED"
    request {
        method POST()
        url "/api/payments"
        headers {
            contentType applicationJson()
            header("Idempotency-Key", $(consumer(regex('.+')), producer('idem-decline-1')))
        }
        body(
                bookingId: $(consumer(regex('.+')), producer('bkg-2')),
                amount: $(consumer(regex('[0-9]+(\\.[0-9]+)?')), producer(25.00)),
                currency: "USD",
                cardNumber: "4000000000000000",
                forceDecline: false
        )
    }
    response {
        status 402
        headers { contentType applicationJson() }
        body(
                status: 402,
                code: "PAYMENT_DECLINED",
                message: $(consumer('Payment declined'), producer(regex('.+'))),
                path: "/api/payments"
        )
    }
}
