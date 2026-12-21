package com.tomatolive.auth.service.impl;

import com.tomatolive.auth.domain.ActorPrincipal;
import com.tomatolive.auth.domain.Role;
import com.tomatolive.auth.service.JwtTokenService;
import com.tomatolive.config.AppProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

@Service
public class JwtTokenServiceImpl implements JwtTokenService {

    private static final long DEFAULT_EXPIRATION_SECONDS = 86_400L;
    private static final int MIN_HS256_SECRET_BYTES = 32;

    private final AppProperties properties;

    public JwtTokenServiceImpl(AppProperties properties) {
        this.properties = properties;
    }

    @Override
    public String issueToken(ActorPrincipal principal) {
        Instant now = Instant.now();
        long ttlSeconds = properties.jwt() != null && properties.jwt().expirationSeconds() > 0
                ? properties.jwt().expirationSeconds()
                : DEFAULT_EXPIRATION_SECONDS;

        return Jwts.builder()
                .subject(principal.actorId())
                .claim("role", principal.role().name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(ttlSeconds)))
                .signWith(signingKey(), Jwts.SIG.HS256)
                .compact();
    }

    @Override
    public ActorPrincipal verifyToken(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(signingKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();

        String subject = claims.getSubject();
        String roleClaim = claims.get("role", String.class);
        if (subject == null || subject.isBlank() || roleClaim == null || roleClaim.isBlank()) {
            throw new IllegalArgumentException("JWT missing required sub or role claim");
        }
        return new ActorPrincipal(subject, Role.valueOf(roleClaim));
    }

    private SecretKey signingKey() {
        String secret = properties.jwt() != null ? properties.jwt().secret() : null;
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("app.jwt.secret must be configured");
        }
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < MIN_HS256_SECRET_BYTES) {
            throw new IllegalStateException("app.jwt.secret must be at least 32 bytes for HS256");
        }
        return Keys.hmacShaKeyFor(keyBytes);
    }
}
