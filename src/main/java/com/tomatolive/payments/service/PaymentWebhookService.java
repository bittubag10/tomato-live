package com.tomatolive.payments.service;

import com.tomatolive.payments.dto.response.PaymentWebhookResponse;

public interface PaymentWebhookService {

    PaymentWebhookResponse processWebhook(String signatureHeader, byte[] rawBody);
}
