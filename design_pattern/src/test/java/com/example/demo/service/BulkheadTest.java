package com.example.demo.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
public class BulkheadTest {

    @Autowired
    private PaymentService paymentService;

    @Test
    void testProgrammaticSemaphoreBulkhead() throws InterruptedException {
        System.out.println("\n=== Testing Programmatic Bulkhead Pattern ===");
        System.out.println("Test: Bulkhead should limit concurrent calls to 3\n");

        ExecutorService executor = Executors.newFixedThreadPool(10);
        List<Future<String>> futures = new ArrayList<>();
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger rejectedCount = new AtomicInteger(0);

        long startTime = System.currentTimeMillis();

        // Submit 10 concurrent requests
        for (int i = 0; i < 10; i++) {
            final int orderId = i;
            Future<String> future = executor.submit(() -> {
                try {
                    return paymentService.processPaymentSemaphoreProgrammatic((long) orderId, 100.0);
                } catch (Exception e) {
                    return "ERROR: " + e.getMessage();
                }
            });
            futures.add(future);
        }

        // Collect results
        for (int i = 0; i < futures.size(); i++) {
            try {
                String result = futures.get(i).get(5, TimeUnit.SECONDS);
                if (result.contains("Payment processed successfully")) {
                    successCount.incrementAndGet();
                    System.out.println("Order " + i + " ✓ SUCCEEDED");
                } else if (result.contains("rejected") || result.contains("capacity")) {
                    rejectedCount.incrementAndGet();
                    System.out.println("Order " + i + " ✗ REJECTED: " + result);
                } else {
                    rejectedCount.incrementAndGet();
                    System.out.println("Order " + i + " ✗ FAILED: " + result);
                }
            } catch (TimeoutException e) {
                rejectedCount.incrementAndGet();
                System.out.println("Order " + i + " ⏱ TIMEOUT");
            } catch (Exception e) {
                rejectedCount.incrementAndGet();
                System.out.println("Order " + i + " ✗ EXCEPTION: " + e.getMessage());
            }
        }

        long duration = System.currentTimeMillis() - startTime;

        System.out.println("\n📊 Programmatic Bulkhead Results:");
        System.out.println("┌─────────────────────────────────────────┐");
        System.out.println("│ Total requests: 10                      │");
        System.out.println("│ Successful: " + String.format("%-2d", successCount.get()) + "                               │");
        System.out.println("│ Rejected: " + String.format("%-2d", rejectedCount.get()) + "                                │");
        System.out.println("│ Max allowed: 3                         │");
        System.out.println("│ Duration: " + duration + "ms                          │");
        System.out.println("└─────────────────────────────────────────┘");

        // Should have exactly 3 successes (max concurrent calls)
        assertThat(successCount.get()).isEqualTo(3);
        assertThat(rejectedCount.get()).isEqualTo(7);

        System.out.println("\n✓ Programmatic Bulkhead test passed!");
        executor.shutdown();
        executor.awaitTermination(5, TimeUnit.SECONDS);
    }
}