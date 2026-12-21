package com.tomatolive.eval.mapper;

import com.tomatolive.auth.entity.UserEntity;
import com.tomatolive.eval.dto.response.BasicActorResponse;
import com.tomatolive.eval.dto.response.RiderActorResponse;
import org.springframework.stereotype.Component;

@Component
public class EvalMapper {

    public RiderActorResponse toRiderActor(UserEntity user, String token) {
        return new RiderActorResponse(user.getId(), token, user.getCapacity());
    }

    public BasicActorResponse toBasicActor(UserEntity user, String token) {
        return new BasicActorResponse(user.getId(), token);
    }
}
