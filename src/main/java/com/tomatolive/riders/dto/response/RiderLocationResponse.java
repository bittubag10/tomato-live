package com.tomatolive.riders.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

public record RiderLocationResponse(
        @JsonProperty("rider_id") String riderId,
        double lat,
        double lng,
        @JsonProperty("last_seen") Instant lastSeen,
        @JsonProperty("ttl_seconds") long ttlSeconds
) {
}
