package com.tomatolive.support.service.impl;

import com.tomatolive.support.dto.response.OrderContextSummary;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
public class SupportLlmClient {

    private static final Logger log = LoggerFactory.getLogger(SupportLlmClient.class);

    private final String apiKey;
    private final String baseUrl;
    private final String model;
    private final Duration timeout;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public SupportLlmClient(
            @Value("${app.support.ai-api-key:}") String apiKey,
            @Value("${app.support.ai-base-url:https://api.openai.com/v1}") String baseUrl,
            @Value("${app.support.ai-model:gpt-4o-mini}") String model,
            @Value("${app.support.ai-timeout-ms:4000}") long timeoutMs,
            ObjectMapper objectMapper
    ) {
        this.apiKey = apiKey != null ? apiKey.trim() : "";
        this.baseUrl = baseUrl != null ? baseUrl.replaceAll("/+$", "") : "https://api.openai.com/v1";
        this.model = model;
        this.timeout = Duration.ofMillis(Math.max(500L, timeoutMs));
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(this.timeout)
                .build();
    }

    public boolean isConfigured() {
        return !apiKey.isEmpty();
    }

    public Optional<String> ask(String question, OrderContextSummary context, boolean pendingDispatchOffer) {
        if (!isConfigured()) {
            return Optional.empty();
        }

        try {
            String systemPrompt = buildSystemPrompt(context, pendingDispatchOffer);
            String payload = objectMapper.writeValueAsString(Map.of(
                    "model", model,
                    "temperature", 0.1,
                    "messages", List.of(
                            Map.of("role", "system", "content", systemPrompt),
                            Map.of("role", "user", "content", question)
                    )
            ));

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/chat/completions"))
                    .timeout(timeout)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .POST(HttpRequest.BodyPublishers.ofString(payload))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.warn("Support LLM provider returned HTTP {}; falling back to deterministic response", response.statusCode());
                return Optional.empty();
            }

            JsonNode root = objectMapper.readTree(response.body());
            JsonNode contentNode = root.path("choices").path(0).path("message").path("content");
            if (contentNode.isMissingNode() || contentNode.asText().isBlank()) {
                log.warn("Support LLM provider returned empty content; falling back to deterministic response");
                return Optional.empty();
            }
            return Optional.of(contentNode.asText().trim());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            log.warn("Support LLM request interrupted; falling back to deterministic response");
            return Optional.empty();
        } catch (Exception ex) {
            log.warn("Support LLM request failed ({}); falling back to deterministic response", ex.getClass().getSimpleName());
            return Optional.empty();
        }
    }

    private static String buildSystemPrompt(OrderContextSummary context, boolean pendingDispatchOffer) {
        StringBuilder sb = new StringBuilder();
        sb.append("You are Tomato Live customer support. Be concise, accurate, and strictly grounded in the facts below. ")
                .append("Never fabricate ETAs, refund confirmations, statuses, or rider details. ")
                .append("Policy: Orders can be cancelled only while PLACED or ACCEPTED; cancellation is not allowed once READY, PICKED_UP, or DELIVERED.");
        if (context != null) {
            sb.append("\nVerified Order Context: ")
                    .append("order_id=").append(context.orderId())
                    .append(", status=").append(context.status())
                    .append(", payment_status=").append(context.paymentStatus())
                    .append(", rider_id=").append(context.riderId() != null ? context.riderId() : "unassigned")
                    .append(", total=").append(context.total())
                    .append(", updated_at=").append(context.updatedAt())
                    .append(", pending_dispatch_offer=").append(pendingDispatchOffer);
        } else {
            sb.append("\nNo specific order_id was provided.");
        }
        return sb.toString();
    }
}
