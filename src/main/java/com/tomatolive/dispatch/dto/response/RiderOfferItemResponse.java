package com.tomatolive.dispatch.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

public record RiderOfferItemResponse(
        @JsonProperty("offer_id") String offerId,
        @JsonProperty("order_id") String orderId
) {
}
