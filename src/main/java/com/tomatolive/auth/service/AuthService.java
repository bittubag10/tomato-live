package com.tomatolive.auth.service;

import com.tomatolive.auth.dto.request.LoginRequest;
import com.tomatolive.auth.dto.request.RegisterRequest;
import com.tomatolive.auth.dto.response.AuthResponse;

public interface AuthService {

    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);
}
