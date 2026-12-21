package com.tomatolive.tracking.event;

import com.tomatolive.orders.domain.OrderStatus;

import java.time.Instant;

public record OrderStatusChangedEvent(
        String orderId,
        OrderStatus status,
        String riderId,
        Instant timestamp
) {
}
