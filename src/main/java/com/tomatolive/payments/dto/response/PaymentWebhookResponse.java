package com.tomatolive.payments.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

public record PaymentWebhookResponse(
        String status,
        @JsonProperty("event_id") String eventId
) {
}
