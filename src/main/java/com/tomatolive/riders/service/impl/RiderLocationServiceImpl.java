package com.tomatolive.riders.service.impl;

import com.tomatolive.auth.domain.ActorPrincipal;
import com.tomatolive.auth.domain.Role;
import com.tomatolive.common.error.ApiException;
import com.tomatolive.riders.dto.request.UpdateRiderLocationRequest;
import com.tomatolive.riders.dto.response.OnlineRiderLocation;
import com.tomatolive.riders.dto.response.RiderCoordinates;
import com.tomatolive.riders.dto.response.RiderLocationResponse;
import com.tomatolive.riders.mapper.RiderMapper;
import com.tomatolive.riders.service.RiderLocationService;
import com.tomatolive.tracking.event.RiderLocationUpdatedEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.GeoResult;
import org.springframework.data.geo.GeoResults;
import org.springframework.data.geo.Metrics;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.domain.geo.GeoReference;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class RiderLocationServiceImpl implements RiderLocationService {

    private static final String RIDER_GEO_KEY = "riders:geo";
    private static final String RIDER_ALIVE_PREFIX = "rider:alive:";
    private static final Duration HEARTBEAT_TTL = Duration.ofSeconds(60);

    private final StringRedisTemplate redisTemplate;
    private final RiderMapper riderMapper;
    private final ApplicationEventPublisher eventPublisher;

    public RiderLocationServiceImpl(
            StringRedisTemplate redisTemplate,
            RiderMapper riderMapper,
            ApplicationEventPublisher eventPublisher
    ) {
        this.redisTemplate = redisTemplate;
        this.riderMapper = riderMapper;
        this.eventPublisher = eventPublisher;
    }

    @Override
    public RiderLocationResponse updateLocation(
            String riderId,
            UpdateRiderLocationRequest request,
            ActorPrincipal principal
    ) {
        enforceRiderOwnership(riderId, principal);

        redisTemplate.opsForGeo().add(RIDER_GEO_KEY, new Point(request.lng(), request.lat()), riderId);

        Instant now = Instant.now();
        redisTemplate.opsForValue().set(RIDER_ALIVE_PREFIX + riderId, now.toString(), HEARTBEAT_TTL);
        eventPublisher.publishEvent(new RiderLocationUpdatedEvent(riderId, request.lat(), request.lng(), now));

        return riderMapper.toLocationResponse(
                riderId,
                request.lat(),
                request.lng(),
                now,
                HEARTBEAT_TTL.toSeconds()
        );
    }

    @Override
    public Optional<RiderCoordinates> getLastKnownLocation(String riderId) {
        if (riderId == null || riderId.isBlank()) {
            return Optional.empty();
        }
        List<Point> positions = redisTemplate.opsForGeo().position(RIDER_GEO_KEY, riderId);
        if (positions == null || positions.isEmpty() || positions.get(0) == null) {
            return Optional.empty();
        }
        Point point = positions.get(0);
        return Optional.of(new RiderCoordinates(point.getY(), point.getX()));
    }

    @Override
    public List<OnlineRiderLocation> findOnlineRidersNear(double lat, double lng, double radiusKm, int limit) {
        if (limit <= 0 || radiusKm <= 0) {
            return List.of();
        }

        RedisGeoCommands.GeoSearchCommandArgs args = RedisGeoCommands.GeoSearchCommandArgs.newGeoSearchArgs()
                .includeDistance()
                .includeCoordinates()
                .sortAscending();

        GeoResults<RedisGeoCommands.GeoLocation<String>> results = redisTemplate.opsForGeo().search(
                RIDER_GEO_KEY,
                GeoReference.fromCoordinate(lng, lat),
                new Distance(radiusKm, Metrics.KILOMETERS),
                args
        );

        if (results == null) {
            return List.of();
        }

        List<OnlineRiderLocation> onlineRiders = new ArrayList<>();
        List<String> staleMembers = new ArrayList<>();

        for (GeoResult<RedisGeoCommands.GeoLocation<String>> result : results) {
            RedisGeoCommands.GeoLocation<String> location = result.getContent();
            String riderId = location.getName();
            if (riderId == null) {
                continue;
            }

            boolean alive = Boolean.TRUE.equals(redisTemplate.hasKey(RIDER_ALIVE_PREFIX + riderId));
            if (!alive) {
                staleMembers.add(riderId);
                continue;
            }

            Point point = location.getPoint();
            double riderLng = point != null ? point.getX() : 0.0;
            double riderLat = point != null ? point.getY() : 0.0;
            double distanceKm = result.getDistance() != null ? result.getDistance().getValue() : 0.0;

            onlineRiders.add(riderMapper.toOnlineRiderLocation(riderId, riderLat, riderLng, distanceKm));
            if (onlineRiders.size() >= limit) {
                break;
            }
        }

        if (!staleMembers.isEmpty()) {
            redisTemplate.opsForGeo().remove(RIDER_GEO_KEY, staleMembers.toArray(String[]::new));
        }

        return onlineRiders;
    }

    private static void enforceRiderOwnership(String riderId, ActorPrincipal principal) {
        if (principal == null) {
            throw ApiException.unauthorized("UNAUTHORIZED", "Authentication is required");
        }
        if (principal.role() == Role.ADMIN) {
            return;
        }
        if (principal.role() != Role.RIDER || !principal.actorId().equals(riderId)) {
            throw ApiException.forbidden("FORBIDDEN", "Riders may only update their own location");
        }
    }
}
