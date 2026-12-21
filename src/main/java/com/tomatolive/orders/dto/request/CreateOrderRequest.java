package com.tomatolive.orders.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CreateOrderRequest(
        @JsonProperty("customer_id") String customerId,
        @NotBlank @JsonProperty("restaurant_id") String restaurantId,
        @NotNull @DecimalMin("0.01") BigDecimal total,
        @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") @JsonProperty("dest_lat") Double destLat,
        @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") @JsonProperty("dest_lng") Double destLng
) {
}
