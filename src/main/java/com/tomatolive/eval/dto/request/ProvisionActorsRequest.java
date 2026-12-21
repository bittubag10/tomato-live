package com.tomatolive.eval.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Min;

public record ProvisionActorsRequest(
        @Min(0) Integer riders,
        @Min(0) Integer restaurants,
        @Min(0) Integer customers,
        NearLocationRequest near,
        @JsonProperty("rider_capacity") @Min(1) Integer riderCapacity
) {
}
