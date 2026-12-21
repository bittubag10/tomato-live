package com.tomatolive.orders.service;

import com.tomatolive.auth.domain.ActorPrincipal;
import com.tomatolive.orders.dto.request.CreateOrderRequest;
import com.tomatolive.orders.dto.request.UpdateOrderStatusRequest;
import com.tomatolive.orders.dto.response.OrderResponse;

public interface OrderService {

    record OrderCreateResult(OrderResponse order, boolean created) {
    }

    OrderCreateResult createOrder(String idempotencyKey, CreateOrderRequest request, ActorPrincipal principal);

    OrderResponse getOrder(String orderId, ActorPrincipal principal);

    OrderResponse transitionStatus(String orderId, UpdateOrderStatusRequest request, ActorPrincipal principal);
}
