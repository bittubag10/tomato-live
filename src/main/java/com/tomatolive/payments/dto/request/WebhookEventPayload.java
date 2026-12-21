package com.tomatolive.payments.dto.request;

public record WebhookEventPayload(
        String id,
        String type,
        WebhookEventData data
) {
}
