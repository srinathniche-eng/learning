package contracts.movie

import org.springframework.cloud.contract.spec.Contract

Contract.make {
    description "Returns the seeded show 1 with its base price so bookings can be priced"
    request {
        method GET()
        url "/api/shows/1"
    }
    response {
        status OK()
        headers { contentType applicationJson() }
        body(
                id: 1,
                movieId: $(consumer(1), producer(regex('[0-9]+'))),
                screen: $(consumer("Screen 1"), producer(regex('.+'))),
                startsAt: $(consumer("2026-01-01T00:00:00Z"), producer(regex('.+'))),
                totalSeats: $(consumer(50), producer(regex('[0-9]+'))),
                basePrice: $(consumer(12.50), producer(regex('[0-9]+(\\.[0-9]+)?')))
        )
    }
}
