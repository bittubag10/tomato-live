package com.tomatolive.support.controller;

import com.tomatolive.config.OpenApiConfig;
import com.tomatolive.support.dto.request.SupportAskRequest;
import com.tomatolive.support.dto.response.SupportAskResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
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

    @PostMapping("/ask")
    @ResponseStatus(HttpStatus.NOT_IMPLEMENTED)
    @Operation(summary = "Ask a support question")
    public SupportAskResponse ask(@RequestBody(required = false) SupportAskRequest request) {
        // TODO(M7): Implement grounded support Q&A using Spring AI + Redis vector store
        return new SupportAskResponse("TODO", "POST /api/support/ask");
    }
}
