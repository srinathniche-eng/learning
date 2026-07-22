package com.example.moviebooking.movie.contract;

import io.restassured.module.mockmvc.RestAssuredMockMvc;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Base class for the generated provider verification tests. Runs the real
 * application context (with the seeded show id 1) behind MockMvc so the
 * contracts are verified against the actual controllers and serialization.
 */
@SpringBootTest
@AutoConfigureMockMvc
abstract class ContractBase {

    @Autowired
    private MockMvc mockMvc;

    @BeforeEach
    void setup() {
        RestAssuredMockMvc.mockMvc(mockMvc);
    }
}
