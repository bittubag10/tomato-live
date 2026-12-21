package com.tomatolive.eval;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.tomatolive.auth.ActorPrincipal;
import com.tomatolive.auth.JwtTokenService;
import com.tomatolive.auth.Role;
import com.tomatolive.auth.UserEntity;
import com.tomatolive.auth.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/eval")
@ConditionalOnProperty(name = "app.eval.hooks-enabled", havingValue = "true")
public class EvalController {

    private final UserRepository userRepository;
    private final JwtTokenService jwtTokenService;

    public EvalController(UserRepository userRepository, JwtTokenService jwtTokenService) {
        this.userRepository = userRepository;
        this.jwtTokenService = jwtTokenService;
    }

    @PostMapping("/actors")
    @Transactional
    public ResponseEntity<ProvisionActorsResponse> provisionActors(
            @Valid @RequestBody(required = false) ProvisionActorsRequest request
    ) {
        ProvisionActorsRequest req = request != null ? request : new ProvisionActorsRequest(0, 0, 0, null, 1);
        int riderCount = req.riders() != null ? req.riders() : 0;
        int restaurantCount = req.restaurants() != null ? req.restaurants() : 0;
        int customerCount = req.customers() != null ? req.customers() : 0;
        int riderCapacity = req.riderCapacity() != null && req.riderCapacity() > 0 ? req.riderCapacity() : 1;

        Instant now = Instant.now();
        List<UserEntity> toSave = new ArrayList<>(riderCount + restaurantCount + customerCount);

        List<RiderActor> riders = new ArrayList<>(riderCount);
        for (int i = 0; i < riderCount; i++) {
            String id = UUID.randomUUID().toString();
            toSave.add(new UserEntity(id, Role.RIDER, riderCapacity, now));
            String token = jwtTokenService.issueToken(new ActorPrincipal(id, Role.RIDER));
            riders.add(new RiderActor(id, token, riderCapacity));
        }

        List<BasicActor> restaurants = new ArrayList<>(restaurantCount);
        for (int i = 0; i < restaurantCount; i++) {
            String id = UUID.randomUUID().toString();
            toSave.add(new UserEntity(id, Role.RESTAURANT, 1, now));
            String token = jwtTokenService.issueToken(new ActorPrincipal(id, Role.RESTAURANT));
            restaurants.add(new BasicActor(id, token));
        }

        List<BasicActor> customers = new ArrayList<>(customerCount);
        for (int i = 0; i < customerCount; i++) {
            String id = UUID.randomUUID().toString();
            toSave.add(new UserEntity(id, Role.CUSTOMER, 1, now));
            String token = jwtTokenService.issueToken(new ActorPrincipal(id, Role.CUSTOMER));
            customers.add(new BasicActor(id, token));
        }

        if (!toSave.isEmpty()) {
            userRepository.saveAll(toSave);
        }

        return ResponseEntity.ok(new ProvisionActorsResponse(riders, restaurants, customers));
    }

    public record ProvisionActorsRequest(
            @Min(0) Integer riders,
            @Min(0) Integer restaurants,
            @Min(0) Integer customers,
            NearLocation near,
            @JsonProperty("rider_capacity") @Min(1) Integer riderCapacity
    ) {
    }

    public record NearLocation(double lat, double lng) {
    }

    public record ProvisionActorsResponse(
            List<RiderActor> riders,
            List<BasicActor> restaurants,
            List<BasicActor> customers
    ) {
    }

    public record RiderActor(String id, String token, int capacity) {
    }

    public record BasicActor(String id, String token) {
    }
}
