package com.tomatolive.orders.controller;

import com.tomatolive.config.OpenApiConfig;
import com.tomatolive.orders.dto.request.CreateOrderRequest;
import com.tomatolive.orders.dto.request.UpdateOrderStatusRequest;
import com.tomatolive.orders.dto.response.OrderStubResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequestMapping("/api/orders")
@Tag(name = "Orders", description = "Order lifecycle and retrieval")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH_SCHEME)
public class OrderController {

    @PostMapping
    @ResponseStatus(HttpStatus.NOT_IMPLEMENTED)
    @Operation(summary = "Create a new order")
    public OrderStubResponse createOrder(
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @RequestBody(required = false) CreateOrderRequest request
    ) {
        // TODO(M3): Validate order request, enforce idempotency_key uniqueness, persist order
        return new OrderStubResponse("TODO", "POST /api/orders");
    }

    @PostMapping("/{id}/status")
    @ResponseStatus(HttpStatus.NOT_IMPLEMENTED)
    @Operation(summary = "Transition order status")
    public OrderStubResponse transitionStatus(
            @PathVariable String id,
            @RequestBody(required = false) UpdateOrderStatusRequest request
    ) {
        // TODO(M3): Validate order state machine transition with optimistic locking (@Version)
        return new OrderStubResponse("TODO", "POST /api/orders/" + id + "/status");
    }

    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.NOT_IMPLEMENTED)
    @Operation(summary = "Get order details")
    public OrderStubResponse getOrder(@PathVariable String id) {
        // TODO(M3): Fetch order details and current assignment state
        return new OrderStubResponse("TODO", "GET /api/orders/" + id);
    }
}
