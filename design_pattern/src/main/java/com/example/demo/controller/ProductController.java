package com.example.demo.controller;

import com.example.demo.dto.ProductResponse;
import com.example.demo.service.ExternalProductService;
import com.example.demo.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Slf4j
public class ProductController {

    private final ExternalProductService externalProductService;
    private final PaymentService paymentService;

    @GetMapping("/product/{id}")
    public ResponseEntity<ProductResponse> getProduct(@PathVariable Long id) {
        log.info("GET /api/product/{}", id);
        ProductResponse response = externalProductService.getProduct(id);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/payment/semaphore/{orderId}")
    public ResponseEntity<String> processPaymentSemaphore(
            @PathVariable Long orderId,
            @RequestParam Double amount) {

        try {
            String result = paymentService.processPaymentSemaphore(orderId, amount);
            return ResponseEntity.ok(result);
        } catch (InterruptedException e) {
            return ResponseEntity.status(503).body("Service busy. Please try again.");
        }
    }

    @PostMapping("/payment/threadpool/{orderId}")
    public CompletableFuture<ResponseEntity<String>> processPaymentThreadPool(
            @PathVariable Long orderId,
            @RequestParam Double amount) {

        return paymentService.processPaymentThreadPool(orderId, amount)
                .thenApply(ResponseEntity::ok)
                .exceptionally(ex -> ResponseEntity.status(503).body("Thread pool exhausted"));
    }
}