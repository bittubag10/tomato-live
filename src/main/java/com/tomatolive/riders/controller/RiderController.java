package com.tomatolive.riders.controller;

import com.tomatolive.auth.domain.ActorPrincipal;
import com.tomatolive.config.OpenApiConfig;
import com.tomatolive.riders.dto.request.UpdateRiderLocationRequest;
import com.tomatolive.riders.dto.response.RiderLocationResponse;
import com.tomatolive.riders.service.RiderLocationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequestMapping("/api/riders")
@Tag(name = "Riders", description = "Rider location and presence heartbeats")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH_SCHEME)
public class RiderController {

    private final RiderLocationService riderLocationService;

    public RiderController(RiderLocationService riderLocationService) {
        this.riderLocationService = riderLocationService;
    }

    @PostMapping("/{id}/location")
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Update rider coordinates and 60s presence TTL")
    public RiderLocationResponse updateLocation(
            @PathVariable String id,
            @Valid @RequestBody UpdateRiderLocationRequest request,
            @AuthenticationPrincipal ActorPrincipal principal
    ) {
        return riderLocationService.updateLocation(id, request, principal);
    }
}
