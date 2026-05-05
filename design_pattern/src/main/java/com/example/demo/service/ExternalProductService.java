package com.example.demo.service;

import com.example.demo.dto.ProductResponse;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.concurrent.atomic.AtomicInteger;

@Service
@Slf4j
public class ExternalProductService {

    private final AtomicInteger callCount = new AtomicInteger(0);

    @CircuitBreaker(name = "external-product-service", fallbackMethod = "getProductFallback")
    public ProductResponse getProduct(Long id) {
        int currentCall = callCount.incrementAndGet();
        log.info("Call #{} - External service for product: {}", currentCall, id);

        // Simulate failures to trigger circuit breaker
        if (currentCall == 2 || currentCall == 4) {
            log.warn("Call #{} - Simulating external service failure", currentCall);
            throw new RuntimeException("External service unavailable");
        }

        // Simulate slow response for call 3
        if (currentCall == 3) {
            try {
                log.info("Call #{} - Simulating slow response", currentCall);
                Thread.sleep(800);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        return new ProductResponse(id, "Product-" + id, 99.99 * id, "AVAILABLE", "Success");
    }

    public ProductResponse getProductFallback(Long id, Throwable t) {
        log.error("Circuit breaker FALLBACK triggered for product {}: {}", id, t.getMessage());
        return new ProductResponse(id, "Fallback-Product", 0.0, "FALLBACK",
                "Service temporarily unavailable. Using cached data.");
    }
}