package com.tomatolive.tracking.event;

import java.time.Instant;

public record RiderLocationUpdatedEvent(
        String riderId,
        double lat,
        double lng,
        Instant timestamp
) {
}
