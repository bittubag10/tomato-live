package com.tomatolive.tracking;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/orders")
public class TrackingController {

    @GetMapping(value = "/{id}/track", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter trackOrder(@PathVariable String id) {
        // TODO(M6): Subscribe to Redis Pub/Sub live order & rider location updates and stream SSE events
        SseEmitter emitter = new SseEmitter(30_000L);
        emitter.complete();
        return emitter;
    }
}
