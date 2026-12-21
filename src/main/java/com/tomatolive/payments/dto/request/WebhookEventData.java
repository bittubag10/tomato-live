package com.tomatolive.payments.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

public record WebhookEventData(
        @JsonProperty("order_id") String orderId,
        BigDecimal amount
) {
}
