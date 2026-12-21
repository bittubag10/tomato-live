package com.tomatolive.riders.mapper;

import com.tomatolive.riders.dto.response.OnlineRiderLocation;
import com.tomatolive.riders.dto.response.RiderLocationResponse;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class RiderMapper {

    public RiderLocationResponse toLocationResponse(
            String riderId,
            double lat,
            double lng,
            Instant lastSeen,
            long ttlSeconds
    ) {
        return new RiderLocationResponse(riderId, lat, lng, lastSeen, ttlSeconds);
    }

    public OnlineRiderLocation toOnlineRiderLocation(
            String riderId,
            double lat,
            double lng,
            double distanceKm
    ) {
        return new OnlineRiderLocation(riderId, lat, lng, distanceKm);
    }
}
