package com.tomatolive.tracking.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.tomatolive.orders.domain.OrderStatus;

import java.time.Instant;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record OrderTrackingEventResponse(
        @JsonProperty("event_type") String eventType,
        @JsonProperty("order_id") String orderId,
        OrderStatus status,
        @JsonProperty("rider_id") String riderId,
        Double lat,
        Double lng,
        @JsonProperty("eta_seconds") Long etaSeconds,
        @JsonProperty("eta_minutes") Long etaMinutes,
        Instant timestamp
) {
}
