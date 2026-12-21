package com.tomatolive.support.controller;

import com.tomatolive.auth.domain.ActorPrincipal;
import com.tomatolive.config.OpenApiConfig;
import com.tomatolive.support.dto.request.SupportAskRequest;
import com.tomatolive.support.dto.response.SupportAskResponse;
import com.tomatolive.support.service.SupportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequestMapping("/api/support")
@Tag(name = "Support", description = "Grounded AI customer support Q&A")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH_SCHEME)
public class SupportController {

    private final SupportService supportService;

    public SupportController(SupportService supportService) {
        this.supportService = supportService;
    }

    @PostMapping("/ask")
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Ask a grounded support question")
    public SupportAskResponse ask(
            @Valid @RequestBody SupportAskRequest request,
            @AuthenticationPrincipal ActorPrincipal principal
    ) {
        return supportService.ask(request, principal);
    }
}
