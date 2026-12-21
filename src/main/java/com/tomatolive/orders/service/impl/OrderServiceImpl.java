package com.tomatolive.orders.service.impl;

import com.tomatolive.auth.domain.ActorPrincipal;
import com.tomatolive.auth.domain.Role;
import com.tomatolive.common.error.ApiException;
import com.tomatolive.dispatch.service.DispatchPublisher;
import com.tomatolive.orders.domain.OrderStateMachine;
import com.tomatolive.orders.domain.OrderStatus;
import com.tomatolive.orders.dto.request.CreateOrderRequest;
import com.tomatolive.orders.dto.request.UpdateOrderStatusRequest;
import com.tomatolive.orders.dto.response.OrderResponse;
import com.tomatolive.orders.entity.OrderEntity;
import com.tomatolive.orders.mapper.OrderMapper;
import com.tomatolive.orders.repository.OrderRepository;
import com.tomatolive.orders.service.OrderService;
import com.tomatolive.tracking.event.OrderStatusChangedEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.UUID;

@Service
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final OrderStateMachine stateMachine;
    private final OrderMapper orderMapper;
    private final DispatchPublisher dispatchPublisher;
    private final ApplicationEventPublisher eventPublisher;
    private final TransactionTemplate requiresNewTx;

    public OrderServiceImpl(
            OrderRepository orderRepository,
            OrderStateMachine stateMachine,
            OrderMapper orderMapper,
            DispatchPublisher dispatchPublisher,
            ApplicationEventPublisher eventPublisher,
            PlatformTransactionManager transactionManager
    ) {
        this.orderRepository = orderRepository;
        this.stateMachine = stateMachine;
        this.orderMapper = orderMapper;
        this.dispatchPublisher = dispatchPublisher;
        this.eventPublisher = eventPublisher;
        this.requiresNewTx = new TransactionTemplate(transactionManager);
        this.requiresNewTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Override
    public OrderCreateResult createOrder(
            String idempotencyKey,
            CreateOrderRequest request,
            ActorPrincipal principal
    ) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw ApiException.badRequest("MISSING_IDEMPOTENCY_KEY", "Idempotency-Key header is required");
        }

        String customerId = resolveCustomerId(request, principal);

        var existing = orderRepository.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            return new OrderCreateResult(orderMapper.toResponse(existing.get()), false);
        }

        OrderEntity toSave = OrderEntity.create(
                UUID.randomUUID().toString(),
                customerId,
                request.restaurantId(),
                idempotencyKey,
                request.total(),
                request.destLat(),
                request.destLng(),
                Instant.now()
        );

        try {
            OrderEntity saved = requiresNewTx.execute(status -> orderRepository.saveAndFlush(toSave));
            return new OrderCreateResult(orderMapper.toResponse(saved), true);
        } catch (DataIntegrityViolationException ex) {
            var raced = orderRepository.findByIdempotencyKey(idempotencyKey);
            if (raced.isPresent()) {
                return new OrderCreateResult(orderMapper.toResponse(raced.get()), false);
            }
            throw ex;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getOrder(String orderId, ActorPrincipal principal) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> ApiException.notFound("ORDER_NOT_FOUND", "Order not found: " + orderId));

        enforceReadAccess(order, principal);
        return orderMapper.toResponse(order);
    }

    @Override
    @Transactional
    public OrderResponse transitionStatus(
            String orderId,
            UpdateOrderStatusRequest request,
            ActorPrincipal principal
    ) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> ApiException.notFound("ORDER_NOT_FOUND", "Order not found: " + orderId));

        OrderStatus targetStatus = request.status();
        enforceTransitionPermission(order, targetStatus, principal);
        stateMachine.validateTransition(order.getStatus(), targetStatus, order.getPaymentStatus());

        Instant now = Instant.now();
        order.applyStatus(targetStatus, now);
        OrderEntity saved = orderRepository.saveAndFlush(order);
        eventPublisher.publishEvent(new OrderStatusChangedEvent(
                saved.getId(),
                saved.getStatus(),
                saved.getRiderId(),
                now
        ));

        if (targetStatus == OrderStatus.READY) {
            String readyOrderId = saved.getId();
            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        dispatchPublisher.enqueueOrderReady(readyOrderId);
                    }
                });
            } else {
                dispatchPublisher.enqueueOrderReady(readyOrderId);
            }
        }

        return orderMapper.toResponse(saved);
    }

    private static String resolveCustomerId(CreateOrderRequest request, ActorPrincipal principal) {
        if (principal == null) {
            throw ApiException.unauthorized("UNAUTHORIZED", "Authentication is required");
        }
        if (principal.role() == Role.CUSTOMER) {
            if (request.customerId() != null
                    && !request.customerId().isBlank()
                    && !request.customerId().equals(principal.actorId())) {
                throw ApiException.forbidden("FORBIDDEN", "Cannot create an order for another customer");
            }
            return principal.actorId();
        }
        if (principal.role() == Role.ADMIN) {
            if (request.customerId() == null || request.customerId().isBlank()) {
                throw ApiException.badRequest("MISSING_CUSTOMER_ID", "customer_id is required for ADMIN order creation");
            }
            return request.customerId();
        }
        throw ApiException.forbidden("FORBIDDEN", "Only CUSTOMER or ADMIN can create orders");
    }

    private static void enforceReadAccess(OrderEntity order, ActorPrincipal principal) {
        if (principal == null) {
            throw ApiException.unauthorized("UNAUTHORIZED", "Authentication is required");
        }
        boolean allowed = switch (principal.role()) {
            case ADMIN -> true;
            case CUSTOMER -> order.getCustomerId().equals(principal.actorId());
            case RESTAURANT -> order.getRestaurantId().equals(principal.actorId());
            case RIDER -> principal.actorId().equals(order.getRiderId());
        };
        if (!allowed) {
            throw ApiException.forbidden("FORBIDDEN", "You do not have access to this order");
        }
    }

    private static void enforceTransitionPermission(
            OrderEntity order,
            OrderStatus targetStatus,
            ActorPrincipal principal
    ) {
        if (principal == null) {
            throw ApiException.unauthorized("UNAUTHORIZED", "Authentication is required");
        }
        Role role = principal.role();
        if (role == Role.ADMIN) {
            return;
        }
        boolean allowed = switch (targetStatus) {
            case ACCEPTED, READY -> role == Role.RESTAURANT
                    && order.getRestaurantId().equals(principal.actorId());
            case PICKED_UP, DELIVERED -> role == Role.RIDER
                    && (order.getRiderId() == null || order.getRiderId().equals(principal.actorId()));
            case CANCELLED -> (role == Role.CUSTOMER && order.getCustomerId().equals(principal.actorId()))
                    || (role == Role.RESTAURANT && order.getRestaurantId().equals(principal.actorId()));
            case PLACED -> false;
        };
        if (!allowed) {
            throw ApiException.forbidden(
                    "FORBIDDEN",
                    "Role " + role + " is not permitted to transition this order to " + targetStatus
            );
        }
    }
}
