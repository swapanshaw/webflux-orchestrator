package com.orchestrator.dummy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Dummy endpoints to simulate external API services for testing the orchestrator.
 * Each endpoint returns sample data with a configurable delay to demonstrate parallel vs sequential execution.
 */
@RestController
@RequestMapping("/api/dummy")
public class DummyController {

    private static final Logger log = LoggerFactory.getLogger(DummyController.class);

    @GetMapping("/user")
    public Mono<Map<String, Object>> getUser(@RequestParam(defaultValue = "0") long delayMs) {
        return simulateDelay(delayMs).then(Mono.fromCallable(() -> {
            Map<String, Object> user = new LinkedHashMap<>();
            user.put("id", 1);
            user.put("name", "John Doe");
            user.put("email", "john.doe@example.com");
            user.put("department", "Engineering");
            user.put("timestamp", Instant.now().toString());
            return user;
        }));
    }

    @GetMapping("/orders")
    public Mono<Map<String, Object>> getOrders(@RequestParam(defaultValue = "0") long delayMs) {
        return simulateDelay(delayMs).then(Mono.fromCallable(() -> {
            Map<String, Object> response = new LinkedHashMap<>();
            response.put("userId", 1);
            response.put("orders", List.of(
                    Map.of("orderId", "ORD-001", "amount", 150.00, "status", "DELIVERED"),
                    Map.of("orderId", "ORD-002", "amount", 89.99, "status", "SHIPPED"),
                    Map.of("orderId", "ORD-003", "amount", 299.50, "status", "PROCESSING")
            ));
            response.put("timestamp", Instant.now().toString());
            return response;
        }));
    }

    @GetMapping("/notifications")
    public Mono<Map<String, Object>> getNotifications(@RequestParam(defaultValue = "0") long delayMs) {
        return simulateDelay(delayMs).then(Mono.fromCallable(() -> {
            Map<String, Object> response = new LinkedHashMap<>();
            response.put("userId", 1);
            response.put("unread", 5);
            response.put("notifications", List.of(
                    Map.of("id", "N1", "message", "Your order has been shipped", "type", "ORDER"),
                    Map.of("id", "N2", "message", "New promotion available", "type", "PROMO")
            ));
            response.put("timestamp", Instant.now().toString());
            return response;
        }));
    }

    @GetMapping("/preferences")
    public Mono<Map<String, Object>> getPreferences(@RequestParam(defaultValue = "0") long delayMs) {
        return simulateDelay(delayMs).then(Mono.fromCallable(() -> {
            Map<String, Object> response = new LinkedHashMap<>();
            response.put("userId", 1);
            response.put("theme", "dark");
            response.put("language", "en");
            response.put("notifications_enabled", true);
            response.put("timezone", "UTC");
            response.put("timestamp", Instant.now().toString());
            return response;
        }));
    }

    @PostMapping("/analytics")
    public Mono<Map<String, Object>> postAnalytics(@RequestBody(required = false) Map<String, Object> payload,
                                                    @RequestParam(defaultValue = "0") long delayMs) {
        return simulateDelay(delayMs).then(Mono.fromCallable(() -> {
            log.info("Analytics event received: {}", payload);
            Map<String, Object> response = new LinkedHashMap<>();
            response.put("status", "recorded");
            response.put("eventId", "EVT-" + System.currentTimeMillis());
            response.put("receivedPayload", payload);
            response.put("timestamp", Instant.now().toString());
            return response;
        }));
    }

    @GetMapping("/slow")
    public Mono<Map<String, Object>> slowEndpoint(@RequestParam(defaultValue = "3000") long delayMs) {
        return simulateDelay(delayMs).then(Mono.fromCallable(() -> {
            Map<String, Object> response = new LinkedHashMap<>();
            response.put("message", "This response was intentionally delayed");
            response.put("delayMs", delayMs);
            response.put("timestamp", Instant.now().toString());
            return response;
        }));
    }

    @GetMapping("/error")
    public Mono<Map<String, Object>> errorEndpoint(@RequestParam(defaultValue = "500") int statusCode) {
        return Mono.error(new RuntimeException("Simulated error with status " + statusCode));
    }

    private Mono<Void> simulateDelay(long delayMs) {
        if (delayMs <= 0) {
            return Mono.empty();
        }
        log.debug("Simulating delay of {}ms", delayMs);
        return Mono.delay(java.time.Duration.ofMillis(delayMs)).then();
    }
}
