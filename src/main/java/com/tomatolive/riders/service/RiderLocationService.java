package com.tomatolive.riders.service;

import com.tomatolive.auth.domain.ActorPrincipal;
import com.tomatolive.riders.dto.request.UpdateRiderLocationRequest;
import com.tomatolive.riders.dto.response.OnlineRiderLocation;
import com.tomatolive.riders.dto.response.RiderCoordinates;
import com.tomatolive.riders.dto.response.RiderLocationResponse;

import java.util.List;
import java.util.Optional;

public interface RiderLocationService {

    RiderLocationResponse updateLocation(
            String riderId,
            UpdateRiderLocationRequest request,
            ActorPrincipal principal
    );

    List<OnlineRiderLocation> findOnlineRidersNear(double lat, double lng, double radiusKm, int limit);

    Optional<RiderCoordinates> getLastKnownLocation(String riderId);
}
