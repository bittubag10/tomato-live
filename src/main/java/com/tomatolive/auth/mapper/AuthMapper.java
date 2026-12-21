package com.tomatolive.auth.mapper;

import com.tomatolive.auth.dto.response.AuthResponse;
import com.tomatolive.auth.entity.UserEntity;
import org.springframework.stereotype.Component;

@Component
public class AuthMapper {

    public AuthResponse toAuthResponse(UserEntity user, String accessToken) {
        return new AuthResponse(
                accessToken,
                "Bearer",
                user.getId(),
                user.getRole(),
                user.getEmail()
        );
    }
}
