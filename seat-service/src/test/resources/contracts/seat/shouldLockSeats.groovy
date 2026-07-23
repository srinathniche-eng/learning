package contracts.seat

import org.springframework.cloud.contract.spec.Contract

Contract.make {
    description "Locking available seats returns an ACTIVE lock with a lockId and TTL expiry"
    request {
        method POST()
        url "/api/shows/1/locks"
        headers { contentType applicationJson() }
        body(
                seatIds: $(consumer(["A1", "A2"]), producer(["A1", "A2"])),
                holderId: $(consumer(regex('.+')), producer('holder-1'))
        )
    }
    response {
        status CREATED()
        headers { contentType applicationJson() }
        body(
                lockId: $(consumer('11111111-1111-1111-1111-111111111111'), producer(regex('.+'))),
                showId: 1,
                seatIds: ["A1", "A2"],
                holderId: $(consumer('holder-1'), producer(regex('.+'))),
                status: "ACTIVE",
                expiresAt: $(consumer('2026-01-01T00:02:00Z'), producer(regex('.+')))
        )
    }
}
