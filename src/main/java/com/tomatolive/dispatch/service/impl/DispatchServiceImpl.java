package com.tomatolive.dispatch.service.impl;

import com.tomatolive.auth.domain.ActorPrincipal;
import com.tomatolive.auth.domain.Role;
import com.tomatolive.auth.entity.UserEntity;
import com.tomatolive.auth.repository.UserRepository;
import com.tomatolive.common.error.ApiException;
import com.tomatolive.dispatch.domain.OfferStatus;
import com.tomatolive.dispatch.dto.response.AcceptOfferResponse;
import com.tomatolive.dispatch.dto.response.RiderOffersResponse;
import com.tomatolive.dispatch.entity.DispatchOfferEntity;
import com.tomatolive.dispatch.mapper.DispatchMapper;
import com.tomatolive.dispatch.repository.DispatchOfferRepository;
import com.tomatolive.dispatch.repository.OrderAssignmentRepository;
import com.tomatolive.dispatch.service.DispatchPublisher;
import com.tomatolive.dispatch.service.DispatchService;
import com.tomatolive.orders.domain.OrderStatus;
import com.tomatolive.orders.entity.OrderEntity;
import com.tomatolive.orders.repository.OrderRepository;
import com.tomatolive.riders.dto.response.OnlineRiderLocation;
import com.tomatolive.riders.service.RiderLocationService;
import com.tomatolive.tracking.event.OrderStatusChangedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class DispatchServiceImpl implements DispatchService {

    private static final Logger log = LoggerFactory.getLogger(DispatchServiceImpl.class);
    private static final Duration OFFER_TTL = Duration.ofSeconds(30);
    private static final double SEARCH_RADIUS_KM = 15.0;
    private static final int CANDIDATE_LIMIT = 20;

    private final DispatchOfferRepository dispatchOfferRepository;
    private final OrderAssignmentRepository orderAssignmentRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final RiderLocationService riderLocationService;
    private final DispatchPublisher dispatchPublisher;
    private final DispatchMapper dispatchMapper;
    private final ApplicationEventPublisher eventPublisher;

    public DispatchServiceImpl(
            DispatchOfferRepository dispatchOfferRepository,
            OrderAssignmentRepository orderAssignmentRepository,
            OrderRepository orderRepository,
            UserRepository userRepository,
            RiderLocationService riderLocationService,
            DispatchPublisher dispatchPublisher,
            DispatchMapper dispatchMapper,
            ApplicationEventPublisher eventPublisher
    ) {
        this.dispatchOfferRepository = dispatchOfferRepository;
        this.orderAssignmentRepository = orderAssignmentRepository;
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.riderLocationService = riderLocationService;
        this.dispatchPublisher = dispatchPublisher;
        this.dispatchMapper = dispatchMapper;
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional(readOnly = true)
    public RiderOffersResponse listActiveOffers(String riderId, ActorPrincipal principal) {
        enforceRiderOwnership(riderId, principal);
        List<DispatchOfferEntity> offers = dispatchOfferRepository
                .findByRiderIdAndStatusAndExpiresAtAfterOrderByCreatedAtAsc(
                        riderId,
                        OfferStatus.PENDING,
                        Instant.now()
                );
        return dispatchMapper.toOffersResponse(offers);
    }

    @Override
    @Transactional
    public AcceptOfferResponse acceptOffer(String riderId, String offerId, ActorPrincipal principal) {
        enforceRiderOwnership(riderId, principal);
        Instant now = Instant.now();

        UserEntity rider = userRepository.findByIdForUpdate(riderId)
                .orElseThrow(() -> ApiException.notFound("RIDER_NOT_FOUND", "Rider not found: " + riderId));

        DispatchOfferEntity offer = dispatchOfferRepository.findById(offerId)
                .orElseThrow(() -> ApiException.conflict("OFFER_NOT_AVAILABLE", "Offer not found or unavailable"));

        if (!offer.getRiderId().equals(riderId)) {
            throw ApiException.forbidden("FORBIDDEN", "Offer does not belong to this rider");
        }

        if (offer.getStatus() != OfferStatus.PENDING || !offer.getExpiresAt().isAfter(now)) {
            throw ApiException.conflict("OFFER_NOT_AVAILABLE", "Offer is no longer pending or has expired");
        }

        long activeAssignments = orderAssignmentRepository.countActiveAssignmentsForRider(riderId);
        if (activeAssignments >= rider.getCapacity()) {
            throw ApiException.conflict(
                    "RIDER_CAPACITY_EXCEEDED",
                    "Rider has reached maximum active capacity of " + rider.getCapacity()
            );
        }

        int claimed = orderAssignmentRepository.insertIfAbsent(offer.getOrderId(), riderId, now);
        if (claimed == 0) {
            throw ApiException.conflict("ORDER_ALREADY_ASSIGNED", "Order has already been assigned to another rider");
        }

        int orderUpdated = orderRepository.assignRiderIfReadyAndUnassigned(offer.getOrderId(), riderId, now);
        if (orderUpdated == 0) {
            throw ApiException.conflict("ORDER_NOT_ASSIGNABLE", "Order is no longer READY or already assigned");
        }

        int offerUpdated = dispatchOfferRepository.markAcceptedIfPendingAndNotExpired(offerId, riderId, now);
        if (offerUpdated == 0) {
            throw ApiException.conflict("OFFER_NOT_AVAILABLE", "Offer could not be accepted");
        }

        dispatchOfferRepository.expireOtherPendingOffers(offer.getOrderId(), offerId);
        eventPublisher.publishEvent(new OrderStatusChangedEvent(
                offer.getOrderId(),
                OrderStatus.READY,
                riderId,
                now
        ));
        return dispatchMapper.toAcceptOfferResponse(offerId, offer.getOrderId(), riderId, now);
    }

    @Override
    @Transactional
    public void offerNextRider(String orderId) {
        OrderEntity order = orderRepository.findById(orderId).orElse(null);
        if (order == null || order.getStatus() != OrderStatus.READY || order.getRiderId() != null) {
            log.warn("Dispatch skipped: orderId={}, restaurantId={}, orderStatus={}, paymentStatus={}, riderId={}, skipReason={}",
                    orderId,
                    order != null ? order.getRestaurantId() : null,
                    order != null ? order.getStatus() : "NOT_FOUND",
                    order != null ? order.getPaymentStatus() : null,
                    order != null ? order.getRiderId() : null,
                    order == null ? "ORDER_NOT_FOUND" : (order.getRiderId() != null ? "ALREADY_ASSIGNED" : "ORDER_NOT_READY"));
            return;
        }

        Instant now = Instant.now();
        if (dispatchOfferRepository.existsByOrderIdAndStatusAndExpiresAtAfter(orderId, OfferStatus.PENDING, now)) {
            log.info("Dispatch skipped: orderId={}, restaurantId={}, orderStatus={}, paymentStatus={}, skipReason=ACTIVE_PENDING_OFFER_EXISTS",
                    orderId, order.getRestaurantId(), order.getStatus(), order.getPaymentStatus());
            return;
        }

        Set<String> excludedRiderIds = dispatchOfferRepository.findByOrderId(orderId).stream()
                .map(DispatchOfferEntity::getRiderId)
                .collect(Collectors.toSet());

        List<OnlineRiderLocation> candidates = riderLocationService.findOnlineRidersNear(
                order.getDestLat(),
                order.getDestLng(),
                SEARCH_RADIUS_KM,
                CANDIDATE_LIMIT
        );
        if (candidates.isEmpty()) {
            log.warn("Dispatch skipped: orderId={}, restaurantId={}, orderStatus={}, paymentStatus={}, candidateCount=0, skipReason=NO_ONLINE_RIDERS_IN_RADIUS_OR_TTL_EXPIRED",
                    orderId, order.getRestaurantId(), order.getStatus(), order.getPaymentStatus());
            return;
        }

        for (OnlineRiderLocation candidate : candidates) {
            String riderId = candidate.riderId();
            if (excludedRiderIds.contains(riderId)) {
                log.debug("Dispatch candidate skipped: orderId={}, riderId={}, skipReason=RIDER_ALREADY_OFFERED", orderId, riderId);
                continue;
            }

            UserEntity rider = userRepository.findById(riderId).orElse(null);
            if (rider == null || rider.getRole() != Role.RIDER) {
                log.debug("Dispatch candidate skipped: orderId={}, riderId={}, skipReason=RIDER_NOT_FOUND_OR_ROLE", orderId, riderId);
                continue;
            }

            long activeCount = orderAssignmentRepository.countActiveAssignmentsForRider(riderId);
            if (activeCount >= rider.getCapacity()) {
                log.debug("Dispatch candidate skipped: orderId={}, riderId={}, activeCount={}, capacity={}, skipReason=RIDER_AT_CAPACITY",
                        orderId, riderId, activeCount, rider.getCapacity());
                continue;
            }

            DispatchOfferEntity offer = DispatchOfferEntity.createPending(
                    UUID.randomUUID().toString(),
                    orderId,
                    riderId,
                    now,
                    now.plus(OFFER_TTL)
            );
            try {
                dispatchOfferRepository.saveAndFlush(offer);
                log.info("Dispatch offer created: offerId={}, orderId={}, restaurantId={}, riderId={}, orderStatus={}, paymentStatus={}, candidateCount={}",
                        offer.getOfferId(), orderId, order.getRestaurantId(), riderId,
                        order.getStatus(), order.getPaymentStatus(), candidates.size());
            } catch (DataIntegrityViolationException ex) {
                log.debug("Offer already exists for order {} and rider {}", orderId, riderId);
            }
            return;
        }

        log.warn("Dispatch skipped: orderId={}, restaurantId={}, orderStatus={}, paymentStatus={}, candidateCount={}, excludedCount={}, skipReason=ALL_CANDIDATES_INELIGIBLE",
                orderId, order.getRestaurantId(), order.getStatus(), order.getPaymentStatus(),
                candidates.size(), excludedRiderIds.size());
    }

    @Override
    @Transactional
    public void expireOverdueOffersAndRequeue() {
        Instant now = Instant.now();
        List<DispatchOfferEntity> overdue = dispatchOfferRepository
                .findByStatusAndExpiresAtLessThanEqual(OfferStatus.PENDING, now);

        for (DispatchOfferEntity offer : overdue) {
            int expired = dispatchOfferRepository.markExpiredIfPending(offer.getOfferId());
            if (expired == 1) {
                OrderEntity order = orderRepository.findById(offer.getOrderId()).orElse(null);
                if (order != null && order.getStatus() == OrderStatus.READY && order.getRiderId() == null) {
                    log.info("Dispatch offer expired and order re-enqueued: offerId={}, orderId={}, riderId={}",
                            offer.getOfferId(), order.getId(), offer.getRiderId());
                    dispatchPublisher.enqueueOrderReady(order.getId());
                }
            }
        }
    }

    @Override
    @Transactional
    public void dispatchPendingReadyOrders() {
        List<OrderEntity> readyUnassigned = orderRepository.findByStatusAndRiderIdIsNull(OrderStatus.READY);
        if (readyUnassigned.isEmpty()) {
            return;
        }
        Instant now = Instant.now();
        for (OrderEntity order : readyUnassigned) {
            if (!dispatchOfferRepository.existsByOrderIdAndStatusAndExpiresAtAfter(order.getId(), OfferStatus.PENDING, now)) {
                offerNextRider(order.getId());
            }
        }
    }

    private static void enforceRiderOwnership(String riderId, ActorPrincipal principal) {
        if (principal == null) {
            throw ApiException.unauthorized("UNAUTHORIZED", "Authentication is required");
        }
        if (principal.role() == Role.ADMIN) {
            return;
        }
        if (principal.role() != Role.RIDER || !principal.actorId().equals(riderId)) {
            throw ApiException.forbidden("FORBIDDEN", "Riders may only access their own offers");
        }
    }
}
