package com.tomatolive.eval.controller;

import com.tomatolive.eval.dto.request.ProvisionActorsRequest;
import com.tomatolive.eval.dto.response.ProvisionActorsResponse;
import com.tomatolive.eval.service.EvalActorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequestMapping("/api/eval")
@ConditionalOnProperty(name = "app.eval.hooks-enabled", havingValue = "true")
@Tag(name = "Eval", description = "Automated evaluation actor provisioning hooks")
public class EvalController {

    private final EvalActorService evalActorService;

    public EvalController(EvalActorService evalActorService) {
        this.evalActorService = evalActorService;
    }

    @PostMapping("/actors")
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Provision test actors and issue JWTs")
    public ProvisionActorsResponse provisionActors(
            @Valid @RequestBody(required = false) ProvisionActorsRequest request
    ) {
        return evalActorService.provisionActors(request);
    }
}
