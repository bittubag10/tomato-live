package com.tomatolive.tracking.controller;

import com.tomatolive.config.OpenApiConfig;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@Validated
@RequestMapping("/api/orders")
@Tag(name = "Tracking", description = "Real-time order and rider SSE stream")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH_SCHEME)
public class TrackingController {

    @GetMapping(value = "/{id}/track", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "Subscribe to live order tracking SSE stream")
    public SseEmitter trackOrder(@PathVariable String id) {
        // TODO(M6): Subscribe to Redis Pub/Sub live order & rider location updates and stream SSE events
        SseEmitter emitter = new SseEmitter(30_000L);
        emitter.complete();
        return emitter;
    }
}
