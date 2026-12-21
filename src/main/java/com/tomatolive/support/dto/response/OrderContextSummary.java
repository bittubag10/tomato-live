package com.tomatolive.support.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.tomatolive.orders.domain.OrderStatus;
import com.tomatolive.orders.domain.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record OrderContextSummary(
        @JsonProperty("order_id") String orderId,
        OrderStatus status,
        @JsonProperty("payment_status") PaymentStatus paymentStatus,
        @JsonProperty("rider_id") String riderId,
        BigDecimal total,
        @JsonProperty("updated_at") Instant updatedAt
) {
}
