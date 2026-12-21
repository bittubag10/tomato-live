package com.tomatolive.payments.security;

import com.tomatolive.config.AppProperties;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;

@Component
public class WebhookSignatureVerifier {

    private static final String HMAC_SHA256 = "HmacSHA256";
    private static final long DEFAULT_TOLERANCE_SECONDS = 300L;

    private final AppProperties properties;

    public WebhookSignatureVerifier(AppProperties properties) {
        this.properties = properties;
    }

    public enum VerificationResult {
        VALID,
        MISSING_OR_MALFORMED,
        EXPIRED,
        INVALID_SIGNATURE
    }

    /**
     * Verifies X-Signature header of the form: t=<unix>,v1=<hex HMAC-SHA256(secret, "<t>.<raw body>")>.
     */
    public VerificationResult verifyWithReason(String signatureHeader, byte[] rawBody) {
        String secret = properties.payment() != null ? properties.payment().webhookSecret() : null;
        if (signatureHeader == null || signatureHeader.isBlank() || secret == null || secret.isBlank() || rawBody == null) {
            return VerificationResult.MISSING_OR_MALFORMED;
        }

        String timestamp = null;
        String v1Hex = null;
        for (String part : signatureHeader.split(",")) {
            String trimmed = part.trim();
            int eq = trimmed.indexOf('=');
            if (eq <= 0) {
                continue;
            }
            String key = trimmed.substring(0, eq).trim();
            String value = trimmed.substring(eq + 1).trim();
            if ("t".equals(key)) {
                timestamp = value;
            } else if ("v1".equals(key)) {
                v1Hex = value;
            }
        }

        if (timestamp == null || timestamp.isBlank() || v1Hex == null || v1Hex.isBlank()) {
            return VerificationResult.MISSING_OR_MALFORMED;
        }

        long parsedTimestamp;
        try {
            parsedTimestamp = Long.parseLong(timestamp);
        } catch (NumberFormatException ex) {
            return VerificationResult.MISSING_OR_MALFORMED;
        }

        long tolerance = properties.payment() != null && properties.payment().signatureToleranceSeconds() > 0
                ? properties.payment().signatureToleranceSeconds()
                : DEFAULT_TOLERANCE_SECONDS;
        long ageSeconds = Math.abs(Instant.now().getEpochSecond() - parsedTimestamp);
        if (ageSeconds > tolerance) {
            return VerificationResult.EXPIRED;
        }

        byte[] actualBytes;
        try {
            actualBytes = HexFormat.of().parseHex(v1Hex);
        } catch (IllegalArgumentException ex) {
            return VerificationResult.MISSING_OR_MALFORMED;
        }

        byte[] expectedBytes = computeHmacSha256(secret, timestamp, rawBody);
        return MessageDigest.isEqual(expectedBytes, actualBytes)
                ? VerificationResult.VALID
                : VerificationResult.INVALID_SIGNATURE;
    }

    public boolean verify(String signatureHeader, byte[] rawBody) {
        return verifyWithReason(signatureHeader, rawBody) == VerificationResult.VALID;
    }

    private static byte[] computeHmacSha256(String secret, String timestamp, byte[] rawBody) {
        try {
            Mac mac = Mac.getInstance(HMAC_SHA256);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_SHA256));
            mac.update(timestamp.getBytes(StandardCharsets.UTF_8));
            mac.update((byte) '.');
            return mac.doFinal(rawBody);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Failed to initialize HMAC-SHA256", ex);
        }
    }
}
