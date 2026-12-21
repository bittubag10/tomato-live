package com.tomatolive.auth.domain;

public record ActorPrincipal(
        String actorId,
        Role role
) {
}
