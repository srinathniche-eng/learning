package contracts.movie

import org.springframework.cloud.contract.spec.Contract

Contract.make {
    description "An unknown movie id yields a 404 with the shared ApiError RESOURCE_NOT_FOUND code"
    request {
        method GET()
        url "/api/movies/999999"
    }
    response {
        status NOT_FOUND()
        headers { contentType applicationJson() }
        body(
                status: 404,
                code: "RESOURCE_NOT_FOUND",
                message: $(consumer('Movie not found'), producer(regex('.+'))),
                path: "/api/movies/999999"
        )
    }
}
