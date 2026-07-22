package contracts.seat

import org.springframework.cloud.contract.spec.Contract

Contract.make {
    description "Confirming an active lock transitions it to CONFIRMED"
    request {
        method POST()
        urlPath($(consumer(regex('/api/locks/[^/]+/confirm')), producer('/api/locks/11111111-1111-1111-1111-111111111111/confirm')))
    }
    response {
        status OK()
        headers { contentType applicationJson() }
        body(
                lockId: $(consumer('11111111-1111-1111-1111-111111111111'), producer(regex('.+'))),
                showId: 1,
                seatIds: ["A1", "A2"],
                holderId: $(consumer('holder-1'), producer(regex('.+'))),
                status: "CONFIRMED",
                expiresAt: $(consumer('2026-01-01T00:02:00Z'), producer(regex('.+')))
        )
    }
}
