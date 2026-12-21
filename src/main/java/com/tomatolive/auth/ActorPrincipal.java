package com.tomatolive.auth;

public record ActorPrincipal(
        String actorId,
        Role role
) {
}
