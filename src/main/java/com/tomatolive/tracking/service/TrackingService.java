package com.tomatolive.tracking.service;

import com.tomatolive.auth.domain.ActorPrincipal;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

public interface TrackingService {

    SseEmitter subscribe(String orderId, ActorPrincipal principal);
}
