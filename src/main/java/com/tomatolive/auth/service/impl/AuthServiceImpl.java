package com.tomatolive.auth.service.impl;

import com.tomatolive.auth.domain.ActorPrincipal;
import com.tomatolive.auth.domain.Role;
import com.tomatolive.auth.dto.request.LoginRequest;
import com.tomatolive.auth.dto.request.RegisterRequest;
import com.tomatolive.auth.dto.response.AuthResponse;
import com.tomatolive.auth.entity.UserEntity;
import com.tomatolive.auth.mapper.AuthMapper;
import com.tomatolive.auth.repository.UserRepository;
import com.tomatolive.auth.service.AuthService;
import com.tomatolive.auth.service.JwtTokenService;
import com.tomatolive.common.error.ApiException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Service
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;
    private final AuthMapper authMapper;

    public AuthServiceImpl(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenService jwtTokenService,
            AuthMapper authMapper
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
        this.authMapper = authMapper;
    }

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (request.role() == Role.ADMIN) {
            throw ApiException.forbidden(
                    "ADMIN_SELF_REGISTER_FORBIDDEN",
                    "Self-registration as ADMIN is not allowed"
            );
        }

        String normalizedEmail = normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw ApiException.conflict(
                    "EMAIL_ALREADY_REGISTERED",
                    "An account with this email already exists"
            );
        }

        String passwordHash = passwordEncoder.encode(request.password());
        UserEntity user = UserEntity.register(
                UUID.randomUUID().toString(),
                normalizedEmail,
                passwordHash,
                request.role(),
                1,
                Instant.now()
        );

        UserEntity saved;
        try {
            saved = userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException ex) {
            throw ApiException.conflict(
                    "EMAIL_ALREADY_REGISTERED",
                    "An account with this email already exists"
            );
        }

        String token = jwtTokenService.issueToken(new ActorPrincipal(saved.getId(), saved.getRole()));
        return authMapper.toAuthResponse(saved, token);
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = normalizeEmail(request.email());
        UserEntity user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> ApiException.unauthorized(
                        "INVALID_CREDENTIALS",
                        "Invalid email or password"
                ));

        if (user.getPasswordHash() == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw ApiException.unauthorized("INVALID_CREDENTIALS", "Invalid email or password");
        }

        String token = jwtTokenService.issueToken(new ActorPrincipal(user.getId(), user.getRole()));
        return authMapper.toAuthResponse(user, token);
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
