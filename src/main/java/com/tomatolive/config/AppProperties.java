package com.tomatolive.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
        Jwt jwt,
        Eval eval,
        Payment payment
) {
    public record Jwt(String secret, long expirationSeconds) {}

    public record Eval(boolean hooksEnabled) {}

    public record Payment(String webhookSecret, long signatureToleranceSeconds) {}
}
