package com.tomatolive.payments.mapper;

import com.tomatolive.payments.dto.response.PaymentWebhookResponse;
import org.springframework.stereotype.Component;

@Component
public class PaymentWebhookMapper {

    public PaymentWebhookResponse toDuplicateResponse(String eventId) {
        return new PaymentWebhookResponse("duplicate_ignored", eventId);
    }

    public PaymentWebhookResponse toProcessedResponse(String eventId) {
        return new PaymentWebhookResponse("processed", eventId);
    }
}
