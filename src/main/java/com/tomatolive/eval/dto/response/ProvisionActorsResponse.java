package com.tomatolive.eval.dto.response;

import java.util.List;

public record ProvisionActorsResponse(
        List<RiderActorResponse> riders,
        List<BasicActorResponse> restaurants,
        List<BasicActorResponse> customers
) {
}
