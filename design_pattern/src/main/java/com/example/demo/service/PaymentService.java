package com.example.demo.service;

import io.github.resilience4j.bulkhead.BulkheadRegistry;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

@Service
@Slf4j
public class PaymentService {

    @Autowired
    private BulkheadRegistry bulkheadRegistry;

    // Programmatic bulkhead - using fully qualified name
    public String processPaymentSemaphoreProgrammatic(Long orderId, Double amount) throws InterruptedException {
        io.github.resilience4j.bulkhead.Bulkhead bulkhead = bulkheadRegistry.bulkhead("payment-processing");

        Supplier<String> decoratedSupplier = io.github.resilience4j.bulkhead.Bulkhead.decorateSupplier(bulkhead, () -> {
            try {
                log.info("Processing payment for order: {}, amount: {} - SEMAPHORE mode", orderId, amount);
                TimeUnit.SECONDS.sleep(2);
                return "Payment processed successfully: " + amount;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return "Payment processing interrupted";
            }
        });

        try {
            return decoratedSupplier.get();
        } catch (Exception e) {
            log.warn("Bulkhead rejected request for order {}: {}", orderId, e.getMessage());
            return "Payment rejected: System at capacity. Please try again later.";
        }
    }

    // Annotation-based bulkhead
    @Bulkhead(name = "payment-processing", type = Bulkhead.Type.SEMAPHORE, fallbackMethod = "paymentFallback")
    public String processPaymentSemaphore(Long orderId, Double amount) throws InterruptedException {
        log.info("Processing payment for order: {}, amount: {} - SEMAPHORE mode", orderId, amount);
        TimeUnit.SECONDS.sleep(2);
        return "Payment processed successfully: " + amount;
    }

    public String paymentFallback(Long orderId, Double amount, Exception ex) {
        log.warn("Bulkhead fallback triggered for order {}: {}", orderId, ex.getMessage());
        return "Payment rejected: System at capacity. Please try again later.";
    }

    @Bulkhead(name = "payment-processing-thread-pool", type = Bulkhead.Type.THREADPOOL, fallbackMethod = "paymentFallbackAsync")
    public CompletableFuture<String> processPaymentThreadPool(Long orderId, Double amount) {
        log.info("Processing payment for order: {}, amount: {} - THREADPOOL mode", orderId, amount);

        return CompletableFuture.supplyAsync(() -> {
            try {
                TimeUnit.SECONDS.sleep(3);
                return "Payment processed successfully (async): " + amount;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return "Payment processing failed";
            }
        });
    }

    public CompletableFuture<String> paymentFallbackAsync(Long orderId, Double amount, Exception ex) {
        log.warn("Thread pool bulkhead fallback triggered for order {}: {}", orderId, ex.getMessage());
        return CompletableFuture.completedFuture("Payment rejected: System at capacity (async). Please try again later.");
    }
}