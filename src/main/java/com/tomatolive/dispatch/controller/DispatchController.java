package com.tomatolive.dispatch.controller;

import com.tomatolive.auth.domain.ActorPrincipal;
import com.tomatolive.config.OpenApiConfig;
import com.tomatolive.dispatch.dto.response.AcceptOfferResponse;
import com.tomatolive.dispatch.dto.response.RiderOffersResponse;
import com.tomatolive.dispatch.service.DispatchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequestMapping("/api/riders")
@Tag(name = "Dispatch", description = "Rider dispatch offers and acceptance")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH_SCHEME)
public class DispatchController {

    private final DispatchService dispatchService;

    public DispatchController(DispatchService dispatchService) {
        this.dispatchService = dispatchService;
    }

    @GetMapping("/{id}/offers")
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "List active dispatch offers for a rider")
    public RiderOffersResponse listOffers(
            @PathVariable String id,
            @AuthenticationPrincipal ActorPrincipal principal
    ) {
        return dispatchService.listActiveOffers(id, principal);
    }

    @PostMapping("/{id}/offers/{offerId}/accept")
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Atomically accept a dispatch offer")
    public AcceptOfferResponse acceptOffer(
            @PathVariable String id,
            @PathVariable String offerId,
            @AuthenticationPrincipal ActorPrincipal principal
    ) {
        return dispatchService.acceptOffer(id, offerId, principal);
    }
}
