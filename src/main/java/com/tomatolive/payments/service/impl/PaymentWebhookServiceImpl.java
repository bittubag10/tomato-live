package com.tomatolive.payments.service.impl;

import com.tomatolive.common.error.ApiException;
import com.tomatolive.orders.repository.OrderRepository;
import com.tomatolive.payments.dto.request.WebhookEventPayload;
import com.tomatolive.payments.dto.response.PaymentWebhookResponse;
import com.tomatolive.payments.mapper.PaymentWebhookMapper;
import com.tomatolive.payments.repository.ProcessedWebhookEventRepository;
import com.tomatolive.payments.security.WebhookSignatureVerifier;
import com.tomatolive.payments.service.PaymentWebhookService;
import com.tomatolive.tracking.event.OrderStatusChangedEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

@Service
public class PaymentWebhookServiceImpl implements PaymentWebhookService {

    private static final String EVENT_PAYMENT_SUCCEEDED = "payment.succeeded";

    private final WebhookSignatureVerifier signatureVerifier;
    private final ProcessedWebhookEventRepository webhookEventRepository;
    private final OrderRepository orderRepository;
    private final ObjectMapper objectMapper;
    private final PaymentWebhookMapper paymentWebhookMapper;
    private final ApplicationEventPublisher eventPublisher;

    public PaymentWebhookServiceImpl(
            WebhookSignatureVerifier signatureVerifier,
            ProcessedWebhookEventRepository webhookEventRepository,
            OrderRepository orderRepository,
            ObjectMapper objectMapper,
            PaymentWebhookMapper paymentWebhookMapper,
            ApplicationEventPublisher eventPublisher
    ) {
        this.signatureVerifier = signatureVerifier;
        this.webhookEventRepository = webhookEventRepository;
        this.orderRepository = orderRepository;
        this.objectMapper = objectMapper;
        this.paymentWebhookMapper = paymentWebhookMapper;
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public PaymentWebhookResponse processWebhook(String signatureHeader, byte[] rawBody) {
        byte[] payloadBytes = rawBody != null ? rawBody : new byte[0];
        var verification = signatureVerifier.verifyWithReason(signatureHeader, payloadBytes);
        switch (verification) {
            case MISSING_OR_MALFORMED -> throw ApiException.badRequest(
                    "INVALID_SIGNATURE_HEADER",
                    "Missing or malformed X-Signature header"
            );
            case EXPIRED -> throw ApiException.unauthorized(
                    "EXPIRED_SIGNATURE",
                    "Webhook signature timestamp is outside tolerance window"
            );
            case INVALID_SIGNATURE -> throw ApiException.unauthorized(
                    "INVALID_SIGNATURE",
                    "Webhook signature verification failed"
            );
            case VALID -> {
            }
        }

        if (payloadBytes.length == 0) {
            throw ApiException.badRequest("EMPTY_PAYLOAD", "Webhook request body must not be empty");
        }

        WebhookEventPayload event;
        try {
            event = objectMapper.readValue(new String(payloadBytes, StandardCharsets.UTF_8), WebhookEventPayload.class);
        } catch (JacksonException ex) {
            throw ApiException.badRequest("MALFORMED_JSON", "Malformed webhook JSON payload");
        }

        if (event == null || event.id() == null || event.id().isBlank()
                || event.type() == null || event.type().isBlank()) {
            throw ApiException.badRequest("INVALID_WEBHOOK_EVENT", "Webhook event must include non-blank id and type");
        }

        int inserted = webhookEventRepository.insertIfAbsent(event.id(), event.type());
        if (inserted == 0) {
            return paymentWebhookMapper.toDuplicateResponse(event.id());
        }

        if (EVENT_PAYMENT_SUCCEEDED.equals(event.type())
                && event.data() != null
                && event.data().orderId() != null
                && !event.data().orderId().isBlank()) {
            orderRepository.findById(event.data().orderId())
                    .ifPresent(order -> {
                        Instant now = Instant.now();
                        order.markPaidAndAcceptIfPlaced(now);
                        eventPublisher.publishEvent(new OrderStatusChangedEvent(
                                order.getId(),
                                order.getStatus(),
                                order.getRiderId(),
                                now
                        ));
                    });
        }

        return paymentWebhookMapper.toProcessedResponse(event.id());
    }
}
