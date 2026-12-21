package com.tomatolive.eval.service.impl;

import com.tomatolive.auth.domain.ActorPrincipal;
import com.tomatolive.auth.domain.Role;
import com.tomatolive.auth.entity.UserEntity;
import com.tomatolive.auth.repository.UserRepository;
import com.tomatolive.auth.service.JwtTokenService;
import com.tomatolive.eval.dto.request.ProvisionActorsRequest;
import com.tomatolive.eval.dto.response.BasicActorResponse;
import com.tomatolive.eval.dto.response.ProvisionActorsResponse;
import com.tomatolive.eval.dto.response.RiderActorResponse;
import com.tomatolive.eval.mapper.EvalMapper;
import com.tomatolive.eval.service.EvalActorService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@ConditionalOnProperty(name = "app.eval.hooks-enabled", havingValue = "true")
public class EvalActorServiceImpl implements EvalActorService {

    private final UserRepository userRepository;
    private final JwtTokenService jwtTokenService;
    private final EvalMapper evalMapper;

    public EvalActorServiceImpl(
            UserRepository userRepository,
            JwtTokenService jwtTokenService,
            EvalMapper evalMapper
    ) {
        this.userRepository = userRepository;
        this.jwtTokenService = jwtTokenService;
        this.evalMapper = evalMapper;
    }

    @Override
    @Transactional
    public ProvisionActorsResponse provisionActors(ProvisionActorsRequest request) {
        ProvisionActorsRequest req = request != null
                ? request
                : new ProvisionActorsRequest(0, 0, 0, null, 1);
        int riderCount = req.riders() != null ? req.riders() : 0;
        int restaurantCount = req.restaurants() != null ? req.restaurants() : 0;
        int customerCount = req.customers() != null ? req.customers() : 0;
        int riderCapacity = req.riderCapacity() != null && req.riderCapacity() > 0 ? req.riderCapacity() : 1;

        Instant now = Instant.now();
        List<UserEntity> toSave = new ArrayList<>(riderCount + restaurantCount + customerCount);

        List<RiderActorResponse> riders = new ArrayList<>(riderCount);
        for (int i = 0; i < riderCount; i++) {
            UserEntity entity = new UserEntity(UUID.randomUUID().toString(), Role.RIDER, riderCapacity, now);
            toSave.add(entity);
            String token = jwtTokenService.issueToken(new ActorPrincipal(entity.getId(), Role.RIDER));
            riders.add(evalMapper.toRiderActor(entity, token));
        }

        List<BasicActorResponse> restaurants = new ArrayList<>(restaurantCount);
        for (int i = 0; i < restaurantCount; i++) {
            UserEntity entity = new UserEntity(UUID.randomUUID().toString(), Role.RESTAURANT, 1, now);
            toSave.add(entity);
            String token = jwtTokenService.issueToken(new ActorPrincipal(entity.getId(), Role.RESTAURANT));
            restaurants.add(evalMapper.toBasicActor(entity, token));
        }

        List<BasicActorResponse> customers = new ArrayList<>(customerCount);
        for (int i = 0; i < customerCount; i++) {
            UserEntity entity = new UserEntity(UUID.randomUUID().toString(), Role.CUSTOMER, 1, now);
            toSave.add(entity);
            String token = jwtTokenService.issueToken(new ActorPrincipal(entity.getId(), Role.CUSTOMER));
            customers.add(evalMapper.toBasicActor(entity, token));
        }

        if (!toSave.isEmpty()) {
            userRepository.saveAll(toSave);
        }

        return new ProvisionActorsResponse(riders, restaurants, customers);
    }
}
