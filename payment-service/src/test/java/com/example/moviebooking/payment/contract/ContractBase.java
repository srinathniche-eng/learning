package com.example.moviebooking.payment.contract;

import io.restassured.module.mockmvc.RestAssuredMockMvc;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;

/**
 * Base class for Spring Cloud Contract generated provider verification tests.
 * The generated tests fire the contract requests through this MockMvc-backed
 * context and assert the real controllers honor the published contracts.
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
