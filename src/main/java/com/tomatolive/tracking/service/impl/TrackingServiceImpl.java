package com.tomatolive.tracking.service.impl;

import com.tomatolive.auth.domain.ActorPrincipal;
import com.tomatolive.orders.domain.OrderStatus;
import com.tomatolive.orders.dto.response.OrderResponse;
import com.tomatolive.orders.entity.OrderEntity;
import com.tomatolive.orders.repository.OrderRepository;
import com.tomatolive.orders.service.OrderService;
import com.tomatolive.riders.dto.response.RiderCoordinates;
import com.tomatolive.riders.service.RiderLocationService;
import com.tomatolive.tracking.dto.response.OrderTrackingEventResponse;
import com.tomatolive.tracking.event.OrderStatusChangedEvent;
import com.tomatolive.tracking.event.RiderLocationUpdatedEvent;
import com.tomatolive.tracking.service.TrackingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class TrackingServiceImpl implements TrackingService {

    private static final Logger log = LoggerFactory.getLogger(TrackingServiceImpl.class);
    private static final long SSE_TIMEOUT_MS = 300_000L;
    private static final List<OrderStatus> TERMINAL_STATUSES = List.of(OrderStatus.DELIVERED, OrderStatus.CANCELLED);

    private final OrderService orderService;
    private final OrderRepository orderRepository;
    private final RiderLocationService riderLocationService;
    private final ConcurrentHashMap<String, Set<SseEmitter>> emittersByOrderId = new ConcurrentHashMap<>();

    public TrackingServiceImpl(
            OrderService orderService,
            OrderRepository orderRepository,
            RiderLocationService riderLocationService
    ) {
        this.orderService = orderService;
        this.orderRepository = orderRepository;
        this.riderLocationService = riderLocationService;
    }

    @Override
    public SseEmitter subscribe(String orderId, ActorPrincipal principal) {
        OrderResponse order = orderService.getOrder(orderId, principal);

        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MS);
        emittersByOrderId.computeIfAbsent(orderId, key -> ConcurrentHashMap.newKeySet()).add(emitter);

        emitter.onCompletion(() -> removeEmitter(orderId, emitter));
        emitter.onTimeout(() -> {
            removeEmitter(orderId, emitter);
            emitter.complete();
        });
        emitter.onError(ex -> removeEmitter(orderId, emitter));

        RiderCoordinates coords = order.riderId() != null
                ? riderLocationService.getLastKnownLocation(order.riderId()).orElse(null)
                : null;

        OrderTrackingEventResponse snapshot = new OrderTrackingEventResponse(
                "snapshot",
                order.id(),
                order.status(),
                order.riderId(),
                coords != null ? coords.lat() : null,
                coords != null ? coords.lng() : null,
                Instant.now()
        );
        sendToEmitter(orderId, emitter, "snapshot", snapshot);

        return emitter;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderStatusChanged(OrderStatusChangedEvent event) {
        Set<SseEmitter> emitters = emittersByOrderId.get(event.orderId());
        if (emitters == null || emitters.isEmpty()) {
            return;
        }

        RiderCoordinates coords = event.riderId() != null
                ? riderLocationService.getLastKnownLocation(event.riderId()).orElse(null)
                : null;

        OrderTrackingEventResponse payload = new OrderTrackingEventResponse(
                "status_update",
                event.orderId(),
                event.status(),
                event.riderId(),
                coords != null ? coords.lat() : null,
                coords != null ? coords.lng() : null,
                event.timestamp()
        );
        broadcast(event.orderId(), emitters, "status_update", payload);
    }

    @EventListener
    public void onRiderLocationUpdated(RiderLocationUpdatedEvent event) {
        if (emittersByOrderId.isEmpty()) {
            return;
        }

        List<OrderEntity> activeOrders = orderRepository.findByRiderIdAndStatusNotIn(
                event.riderId(),
                TERMINAL_STATUSES
        );
        for (OrderEntity order : activeOrders) {
            Set<SseEmitter> emitters = emittersByOrderId.get(order.getId());
            if (emitters == null || emitters.isEmpty()) {
                continue;
            }
            OrderTrackingEventResponse payload = new OrderTrackingEventResponse(
                    "location_update",
                    order.getId(),
                    order.getStatus(),
                    event.riderId(),
                    event.lat(),
                    event.lng(),
                    event.timestamp()
            );
            broadcast(order.getId(), emitters, "location_update", payload);
        }
    }

    private void broadcast(
            String orderId,
            Set<SseEmitter> emitters,
            String eventName,
            OrderTrackingEventResponse payload
    ) {
        for (SseEmitter emitter : List.copyOf(emitters)) {
            sendToEmitter(orderId, emitter, eventName, payload);
        }
    }

    private void sendToEmitter(
            String orderId,
            SseEmitter emitter,
            String eventName,
            OrderTrackingEventResponse payload
    ) {
        try {
            emitter.send(SseEmitter.event().name(eventName).data(payload));
        } catch (IOException | IllegalStateException ex) {
            log.debug("SSE client disconnected for order {}: {}", orderId, ex.getMessage());
            removeEmitter(orderId, emitter);
            try {
                emitter.complete();
            } catch (IllegalStateException ignored) {
                // Already completed
            }
        }
    }

    private void removeEmitter(String orderId, SseEmitter emitter) {
        emittersByOrderId.computeIfPresent(orderId, (key, set) -> {
            set.remove(emitter);
            return set.isEmpty() ? null : set;
        });
    }
}
