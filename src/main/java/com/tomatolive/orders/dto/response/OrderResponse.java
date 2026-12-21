package com.tomatolive.orders.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.tomatolive.orders.domain.OrderStatus;
import com.tomatolive.orders.domain.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record OrderResponse(
        String id,
        @JsonProperty("customer_id") String customerId,
        @JsonProperty("restaurant_id") String restaurantId,
        @JsonProperty("rider_id") String riderId,
        OrderStatus status,
        @JsonProperty("payment_status") PaymentStatus paymentStatus,
        BigDecimal total,
        @JsonProperty("dest_lat") double destLat,
        @JsonProperty("dest_lng") double destLng,
        @JsonProperty("created_at") Instant createdAt,
        @JsonProperty("updated_at") Instant updatedAt
) {
}
