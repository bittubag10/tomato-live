package com.tomatolive.payments;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.tomatolive.common.ApiException;
import com.tomatolive.orders.OrderRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/payments")
public class PaymentWebhookController {

    private static final String EVENT_PAYMENT_SUCCEEDED = "payment.succeeded";

    private final WebhookSignatureVerifier signatureVerifier;
    private final ProcessedWebhookEventRepository webhookEventRepository;
    private final OrderRepository orderRepository;
    private final ObjectMapper objectMapper;

    public PaymentWebhookController(
            WebhookSignatureVerifier signatureVerifier,
            ProcessedWebhookEventRepository webhookEventRepository,
            OrderRepository orderRepository,
            ObjectMapper objectMapper
    ) {
        this.signatureVerifier = signatureVerifier;
        this.webhookEventRepository = webhookEventRepository;
        this.orderRepository = orderRepository;
        this.objectMapper = objectMapper;
    }

    @PostMapping("/webhook")
    @Transactional
    public ResponseEntity<Map<String, Object>> handleWebhook(
            @RequestHeader(value = "X-Signature", required = false) String signature,
            @RequestBody(required = false) byte[] rawBody
    ) {
        byte[] payloadBytes = rawBody != null ? rawBody : new byte[0];
        var verification = signatureVerifier.verifyWithReason(signature, payloadBytes);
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
            return ResponseEntity.ok(Map.of("status", "duplicate_ignored", "event_id", event.id()));
        }

        if (EVENT_PAYMENT_SUCCEEDED.equals(event.type())
                && event.data() != null
                && event.data().orderId() != null
                && !event.data().orderId().isBlank()) {
            orderRepository.findById(event.data().orderId())
                    .ifPresent(order -> order.markPaidAndAcceptIfPlaced(Instant.now()));
        }

        return ResponseEntity.ok(Map.of("status", "processed", "event_id", event.id()));
    }

    public record WebhookEventPayload(
            String id,
            String type,
            WebhookEventData data
    ) {
    }

    public record WebhookEventData(
            @JsonProperty("order_id") String orderId,
            BigDecimal amount
    ) {
    }
}
