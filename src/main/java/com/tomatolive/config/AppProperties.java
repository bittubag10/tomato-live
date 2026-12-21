package com.tomatolive.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
        Auth auth,
        Eval eval,
        Payments payments
) {
    public record Auth(String jwtSecret) {}

    public record Eval(boolean hooksEnabled) {}

    public record Payments(String webhookSecret) {}
}
