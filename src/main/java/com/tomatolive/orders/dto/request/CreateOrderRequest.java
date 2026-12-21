package com.tomatolive.orders.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

public record CreateOrderRequest(
        @JsonProperty("restaurant_id") String restaurantId,
        BigDecimal total,
        @JsonProperty("dest_lat") Double destLat,
        @JsonProperty("dest_lng") Double destLng
) {
}
