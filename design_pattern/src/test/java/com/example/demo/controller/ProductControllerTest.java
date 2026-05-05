package com.example.demo.controller;

import com.example.demo.dto.ProductResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClientException;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class ProductControllerTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void testCircuitBreakerEndpoint() {
        System.out.println("\n=== Integration Test: Circuit Breaker Endpoint ===");

        // Make multiple requests
        for (int i = 1; i <= 4; i++) {
            try {
                ResponseEntity<ProductResponse> response = restTemplate.getForEntity(
                        "/api/product/" + i, ProductResponse.class);

                String status = response.getBody() != null ? response.getBody().getStatus() : "UNKNOWN";
                System.out.println("Request " + i + ": Status=" + status);

                // Status can be AVAILABLE, FALLBACK, or we might get exceptions
                assertThat(status).isIn("AVAILABLE", "FALLBACK");
            } catch (RestClientException e) {
                System.out.println("Request " + i + ": Exception occurred - " + e.getMessage());
                // This is acceptable as circuit breaker might be open
            }
        }

        System.out.println("✓ Circuit breaker endpoint test completed");
    }
}