package com.tomatolive.riders.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

public record OnlineRiderLocation(
        @JsonProperty("rider_id") String riderId,
        double lat,
        double lng,
        @JsonProperty("distance_km") double distanceKm
) {
}
