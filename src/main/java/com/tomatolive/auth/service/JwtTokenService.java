package com.tomatolive.auth.service;

import com.tomatolive.auth.domain.ActorPrincipal;

public interface JwtTokenService {

    String issueToken(ActorPrincipal principal);

    ActorPrincipal verifyToken(String token);
}
