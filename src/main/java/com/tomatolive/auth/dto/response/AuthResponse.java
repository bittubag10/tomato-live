package com.tomatolive.auth.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.tomatolive.auth.domain.Role;

public record AuthResponse(
        @JsonProperty("access_token") String accessToken,
        @JsonProperty("token_type") String tokenType,
        @JsonProperty("user_id") String userId,
        Role role,
        String email
) {
}
