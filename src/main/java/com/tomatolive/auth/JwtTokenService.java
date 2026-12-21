package com.tomatolive.auth;

import com.tomatolive.config.AppProperties;
import org.springframework.stereotype.Service;

@Service
public class JwtTokenService {

    private final AppProperties properties;

    public JwtTokenService(AppProperties properties) {
        this.properties = properties;
    }

    public String issueToken(ActorPrincipal principal) {
        // TODO(M2): Implement HMAC-SHA256 JWT signing using properties.auth().jwtSecret()
        throw new UnsupportedOperationException("JWT issuance not implemented yet");
    }

    public ActorPrincipal verifyToken(String token) {
        // TODO(M2): Implement JWT verification and claim extraction
        throw new UnsupportedOperationException("JWT verification not implemented yet");
    }
}
