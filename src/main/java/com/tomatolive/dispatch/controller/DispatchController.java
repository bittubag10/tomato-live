package com.tomatolive.dispatch.controller;

import com.tomatolive.config.OpenApiConfig;
import com.tomatolive.dispatch.dto.response.AcceptOfferResponse;
import com.tomatolive.dispatch.dto.response.DispatchOffersResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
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

    @GetMapping("/{id}/offers")
    @ResponseStatus(HttpStatus.NOT_IMPLEMENTED)
    @Operation(summary = "List active dispatch offers for a rider")
    public DispatchOffersResponse listOffers(@PathVariable String id) {
        // TODO(M5): Return active non-expired dispatch offers for rider
        return new DispatchOffersResponse("TODO", "GET /api/riders/" + id + "/offers");
    }

    @PostMapping("/{id}/offers/{offerId}/accept")
    @ResponseStatus(HttpStatus.NOT_IMPLEMENTED)
    @Operation(summary = "Atomically accept a dispatch offer")
    public AcceptOfferResponse acceptOffer(
            @PathVariable String id,
            @PathVariable String offerId
    ) {
        // TODO(M5): Atomically claim offer, enforce 30s expiry, rider capacity guard, and order_assignments PK
        return new AcceptOfferResponse("TODO", "POST /api/riders/" + id + "/offers/" + offerId + "/accept");
    }
}
