package com.tomatolive.orders.controller;

import com.tomatolive.auth.domain.ActorPrincipal;
import com.tomatolive.config.OpenApiConfig;
import com.tomatolive.orders.dto.request.CreateOrderRequest;
import com.tomatolive.orders.dto.request.UpdateOrderStatusRequest;
import com.tomatolive.orders.dto.response.OrderResponse;
import com.tomatolive.orders.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    @Operation(summary = "Create a new order with Idempotency-Key")
    public ResponseEntity<OrderResponse> createOrder(
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody CreateOrderRequest request,
            @AuthenticationPrincipal ActorPrincipal principal
    ) {
        var result = orderService.createOrder(idempotencyKey, request, principal);
        HttpStatus status = result.created() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(result.order());
    }

    @PostMapping("/{id}/status")
    @ResponseStatus(HttpStatus.OK)
    @Operation(
            summary = "Transition order status",
            description = "Transitions an order through PLACED -> ACCEPTED -> READY -> PICKED_UP -> DELIVERED (or CANCELLED from PLACED/ACCEPTED). "
                    + "Note: verified payment.succeeded webhooks automatically transition PLACED -> ACCEPTED."
    )
    public OrderResponse transitionStatus(
            @PathVariable String id,
            @Valid @RequestBody UpdateOrderStatusRequest request,
            @AuthenticationPrincipal ActorPrincipal principal
    ) {
        return orderService.transitionStatus(id, request, principal);
    }

    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Get order details")
    public OrderResponse getOrder(
            @PathVariable String id,
            @AuthenticationPrincipal ActorPrincipal principal
    ) {
        return orderService.getOrder(id, principal);
    }
}
