package com.tomatolive.dispatch.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

public record AcceptOfferResponse(
        @JsonProperty("offer_id") String offerId,
        @JsonProperty("order_id") String orderId,
        @JsonProperty("rider_id") String riderId,
        String status,
        @JsonProperty("assigned_at") Instant assignedAt
) {
}
