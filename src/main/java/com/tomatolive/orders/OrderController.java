package com.tomatolive.orders;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    @PostMapping
    public ResponseEntity<Map<String, Object>> createOrder(
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @RequestBody(required = false) Map<String, Object> request
    ) {
        // TODO(M3): Validate order request, enforce idempotency_key uniqueness, persist order
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED)
                .body(Map.of("status", "TODO", "endpoint", "POST /api/orders"));
    }

    @PostMapping("/{id}/status")
    public ResponseEntity<Map<String, Object>> transitionStatus(
            @PathVariable String id,
            @RequestBody(required = false) Map<String, Object> request
    ) {
        // TODO(M3): Validate order state machine transition with optimistic locking (@Version)
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED)
                .body(Map.of("status", "TODO", "endpoint", "POST /api/orders/" + id + "/status"));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getOrder(@PathVariable String id) {
        // TODO(M3): Fetch order details and current assignment state
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED)
                .body(Map.of("status", "TODO", "endpoint", "GET /api/orders/" + id));
    }
}
