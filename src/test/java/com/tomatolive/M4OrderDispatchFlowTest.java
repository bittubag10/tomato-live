package com.tomatolive;

import com.tomatolive.auth.domain.ActorPrincipal;
import com.tomatolive.auth.domain.Role;
import com.tomatolive.auth.entity.UserEntity;
import com.tomatolive.auth.repository.UserRepository;
import com.tomatolive.common.error.ApiException;
import com.tomatolive.config.AppProperties;
import com.tomatolive.dispatch.domain.OfferStatus;
import com.tomatolive.dispatch.dto.response.AcceptOfferResponse;
import com.tomatolive.dispatch.entity.DispatchOfferEntity;
import com.tomatolive.dispatch.mapper.DispatchMapper;
import com.tomatolive.dispatch.repository.DispatchOfferRepository;
import com.tomatolive.dispatch.repository.OrderAssignmentRepository;
import com.tomatolive.dispatch.service.DispatchPublisher;
import com.tomatolive.dispatch.service.impl.DispatchServiceImpl;
import com.tomatolive.orders.domain.OrderStateMachine;
import com.tomatolive.orders.domain.OrderStatus;
import com.tomatolive.orders.domain.PaymentStatus;
import com.tomatolive.orders.dto.request.CreateOrderRequest;
import com.tomatolive.orders.dto.request.UpdateOrderStatusRequest;
import com.tomatolive.orders.entity.OrderEntity;
import com.tomatolive.orders.mapper.OrderMapper;
import com.tomatolive.orders.repository.OrderRepository;
import com.tomatolive.orders.service.impl.OrderServiceImpl;
import com.tomatolive.payments.mapper.PaymentWebhookMapper;
import com.tomatolive.payments.repository.ProcessedWebhookEventRepository;
import com.tomatolive.payments.security.WebhookSignatureVerifier;
import com.tomatolive.payments.service.impl.PaymentWebhookServiceImpl;
import com.tomatolive.riders.dto.response.OnlineRiderLocation;
import com.tomatolive.riders.service.RiderLocationService;
import com.tomatolive.tracking.service.impl.TrackingServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class M4OrderDispatchFlowTest {

    private static final String WEBHOOK_SECRET = "whsec_aiopen_r2_test";

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private ProcessedWebhookEventRepository webhookEventRepository;
    @Mock
    private DispatchOfferRepository dispatchOfferRepository;
    @Mock
    private OrderAssignmentRepository orderAssignmentRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private RiderLocationService riderLocationService;
    @Mock
    private DispatchPublisher dispatchPublisher;
    @Mock
    private ApplicationEventPublisher eventPublisher;
    @Mock
    private PlatformTransactionManager transactionManager;

    private OrderServiceImpl orderService;
    private PaymentWebhookServiceImpl webhookService;
    private DispatchServiceImpl dispatchService;

    private final String customerId = "e971e252-0ec2-4720-813f-27d828e0b4f3";
    private final String restaurantId = "1883dcce-cb57-4039-992f-0a22f943f374";
    private final String riderId = "257148c5-e7a1-477a-bf0b-f614d613a057";
    private final String rider2Id = "357148c5-e7a1-477a-bf0b-f614d613a058";

    @BeforeEach
    void setUp() {
        lenient().when(transactionManager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());

        orderService = new OrderServiceImpl(
                orderRepository,
                new OrderStateMachine(),
                new OrderMapper(),
                dispatchPublisher,
                eventPublisher,
                transactionManager
        );

        AppProperties props = new AppProperties(
                new AppProperties.Jwt("test-jwt-secret-with-at-least-32-bytes-len", 3600),
                new AppProperties.Eval(true),
                new AppProperties.Payment(WEBHOOK_SECRET, 300)
        );
        webhookService = new PaymentWebhookServiceImpl(
                new WebhookSignatureVerifier(props),
                webhookEventRepository,
                orderRepository,
                new ObjectMapper(),
                new PaymentWebhookMapper(),
                eventPublisher
        );

        dispatchService = new DispatchServiceImpl(
                dispatchOfferRepository,
                orderAssignmentRepository,
                orderRepository,
                userRepository,
                riderLocationService,
                dispatchPublisher,
                new DispatchMapper(),
                eventPublisher
        );
    }

    @Test
    void orderToDeliveryAndDispatchFlowWithIdempotencySucceeds() throws Exception {
        ActorPrincipal customer = new ActorPrincipal(customerId, Role.CUSTOMER);
        ActorPrincipal restaurant = new ActorPrincipal(restaurantId, Role.RESTAURANT);
        ActorPrincipal rider = new ActorPrincipal(riderId, Role.RIDER);

        when(orderRepository.findByIdempotencyKey("idem-1")).thenReturn(Optional.empty());
        when(orderRepository.saveAndFlush(any(OrderEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        var created = orderService.createOrder(
                "idem-1",
                new CreateOrderRequest(null, restaurantId, new BigDecimal("299.50"), 12.9716, 77.5946),
                customer
        );
        assertTrue(created.created());
        assertEquals(OrderStatus.PLACED, created.order().status());
        assertEquals(PaymentStatus.PENDING, created.order().paymentStatus());

        OrderEntity order = OrderEntity.create(
                created.order().id(),
                customerId,
                restaurantId,
                "idem-1",
                new BigDecimal("299.50"),
                12.9716,
                77.5946,
                Instant.now()
        );

        // Idempotent replay with same key returns existing order without creating duplicate
        when(orderRepository.findByIdempotencyKey("idem-1")).thenReturn(Optional.of(order));
        var replayed = orderService.createOrder(
                "idem-1",
                new CreateOrderRequest(null, restaurantId, new BigDecimal("299.50"), 12.9716, 77.5946),
                customer
        );
        assertFalse(replayed.created());
        assertEquals(order.getId(), replayed.order().id());
        verify(orderRepository, times(1)).saveAndFlush(any(OrderEntity.class));

        // Signed payment.succeeded webhook -> PAID + ACCEPTED
        String webhookJson = String.format(
                "{\"id\":\"evt_1\",\"type\":\"payment.succeeded\",\"data\":{\"order_id\":\"%s\",\"amount\":299.50}}",
                order.getId()
        );
        byte[] rawBody = webhookJson.getBytes(StandardCharsets.UTF_8);
        String sig = signWebhook(Instant.now().getEpochSecond(), rawBody);

        when(webhookEventRepository.insertIfAbsent("evt_1", "payment.succeeded")).thenReturn(1);
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        var webhookResp = webhookService.processWebhook(sig, rawBody);
        assertEquals("processed", webhookResp.status());
        assertEquals(PaymentStatus.PAID, order.getPaymentStatus());
        assertEquals(OrderStatus.ACCEPTED, order.getStatus());

        // Redundant manual ACCEPTED returns 409 conflict with clear message
        ApiException conflict = assertThrows(ApiException.class, () ->
                orderService.transitionStatus(order.getId(), new UpdateOrderStatusRequest(OrderStatus.ACCEPTED), restaurant)
        );
        assertEquals(HttpStatus.CONFLICT, conflict.getStatus());
        assertTrue(conflict.getMessage().contains("auto-accepted"));

        // Restaurant transitions ACCEPTED -> READY
        var readyResp = orderService.transitionStatus(
                order.getId(),
                new UpdateOrderStatusRequest(OrderStatus.READY),
                restaurant
        );
        assertEquals(OrderStatus.READY, readyResp.status());
        verify(dispatchPublisher).enqueueOrderReady(order.getId());

        // Rider heartbeat present -> Dispatch creates PENDING offer
        UserEntity riderEntity = new UserEntity(riderId, Role.RIDER, 2, Instant.now());
        when(dispatchOfferRepository.existsByOrderIdAndStatusAndExpiresAtAfter(eq(order.getId()), eq(OfferStatus.PENDING), any()))
                .thenReturn(false);
        when(dispatchOfferRepository.findByOrderId(order.getId())).thenReturn(List.of());
        when(riderLocationService.findOnlineRidersNear(anyDouble(), anyDouble(), anyDouble(), anyInt()))
                .thenReturn(List.of(new OnlineRiderLocation(riderId, 12.9716, 77.5946, 0.2)));
        when(userRepository.findById(riderId)).thenReturn(Optional.of(riderEntity));
        when(orderAssignmentRepository.countActiveAssignmentsForRider(riderId)).thenReturn(0L);
        when(dispatchOfferRepository.saveAndFlush(any(DispatchOfferEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        dispatchService.offerNextRider(order.getId());

        ArgumentCaptor<DispatchOfferEntity> offerCaptor = ArgumentCaptor.forClass(DispatchOfferEntity.class);
        verify(dispatchOfferRepository).saveAndFlush(offerCaptor.capture());
        DispatchOfferEntity createdOffer = offerCaptor.getValue();
        assertEquals(OfferStatus.PENDING, createdOffer.getStatus());

        // Rider lists & accepts offer
        when(dispatchOfferRepository.findByRiderIdAndStatusAndExpiresAtAfterOrderByCreatedAtAsc(
                eq(riderId), eq(OfferStatus.PENDING), any()))
                .thenReturn(List.of(createdOffer));
        var offersResp = dispatchService.listActiveOffers(riderId, rider);
        assertEquals(1, offersResp.offers().size());

        when(userRepository.findByIdForUpdate(riderId)).thenReturn(Optional.of(riderEntity));
        when(dispatchOfferRepository.findById(createdOffer.getOfferId())).thenReturn(Optional.of(createdOffer));
        when(orderAssignmentRepository.insertIfAbsent(eq(order.getId()), eq(riderId), any())).thenReturn(1);
        when(orderRepository.assignRiderIfReadyAndUnassigned(eq(order.getId()), eq(riderId), any())).thenReturn(1);
        when(dispatchOfferRepository.markAcceptedIfPendingAndNotExpired(eq(createdOffer.getOfferId()), eq(riderId), any()))
                .thenReturn(1);

        var acceptResp = dispatchService.acceptOffer(riderId, createdOffer.getOfferId(), rider);
        assertEquals("ACCEPTED", acceptResp.status());
        assertNotNull(acceptResp.assignedAt());

        // Rider completes PICKED_UP -> DELIVERED
        ReflectionTestUtils.setField(order, "riderId", riderId);
        assertEquals(OrderStatus.PICKED_UP,
                orderService.transitionStatus(order.getId(), new UpdateOrderStatusRequest(OrderStatus.PICKED_UP), rider).status());
        assertEquals(OrderStatus.DELIVERED,
                orderService.transitionStatus(order.getId(), new UpdateOrderStatusRequest(OrderStatus.DELIVERED), rider).status());
    }

    @Test
    void webhookIdempotencyAndSignatureValidation() throws Exception {
        String orderId = UUID.randomUUID().toString();
        String webhookJson = String.format(
                "{\"id\":\"evt_replay\",\"type\":\"payment.succeeded\",\"data\":{\"order_id\":\"%s\",\"amount\":100.00}}",
                orderId
        );
        byte[] rawBody = webhookJson.getBytes(StandardCharsets.UTF_8);

        long staleTs = Instant.now().getEpochSecond() - 600;
        String staleSig = signWebhook(staleTs, rawBody);
        ApiException expiredEx = assertThrows(ApiException.class, () ->
                webhookService.processWebhook(staleSig, rawBody)
        );
        assertEquals(HttpStatus.UNAUTHORIZED, expiredEx.getStatus());
        assertEquals("EXPIRED_SIGNATURE", expiredEx.getCode());

        String badSig = "t=" + Instant.now().getEpochSecond()
                + ",v1=0000000000000000000000000000000000000000000000000000000000000000";
        ApiException invalidEx = assertThrows(ApiException.class, () ->
                webhookService.processWebhook(badSig, rawBody)
        );
        assertEquals(HttpStatus.UNAUTHORIZED, invalidEx.getStatus());
        assertEquals("INVALID_SIGNATURE", invalidEx.getCode());

        String validSig = signWebhook(Instant.now().getEpochSecond(), rawBody);
        when(webhookEventRepository.insertIfAbsent("evt_replay", "payment.succeeded")).thenReturn(0);

        var duplicateResp = webhookService.processWebhook(validSig, rawBody);
        assertEquals("duplicate_ignored", duplicateResp.status());
        verify(orderRepository, never()).findById(any());
    }

    @Test
    void expiredOrNonPendingOfferReturns409() {
        ActorPrincipal rider = new ActorPrincipal(riderId, Role.RIDER);
        UserEntity riderEntity = new UserEntity(riderId, Role.RIDER, 2, Instant.now());
        when(userRepository.findByIdForUpdate(riderId)).thenReturn(Optional.of(riderEntity));

        DispatchOfferEntity expiredOffer = DispatchOfferEntity.createPending(
                "offer-exp",
                "order-1",
                riderId,
                Instant.now().minusSeconds(60),
                Instant.now().minusSeconds(10)
        );
        when(dispatchOfferRepository.findById("offer-exp")).thenReturn(Optional.of(expiredOffer));

        ApiException ex = assertThrows(ApiException.class, () ->
                dispatchService.acceptOffer(riderId, "offer-exp", rider)
        );
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        assertEquals("OFFER_NOT_AVAILABLE", ex.getCode());
    }

    @Test
    void concurrentAcceptAssignsAtMostOneRider() throws Exception {
        String orderId = UUID.randomUUID().toString();
        UserEntity r1Entity = new UserEntity(riderId, Role.RIDER, 2, Instant.now());
        UserEntity r2Entity = new UserEntity(rider2Id, Role.RIDER, 2, Instant.now());
        DispatchOfferEntity offer1 = DispatchOfferEntity.createPending(
                "offer-1", orderId, riderId, Instant.now(), Instant.now().plusSeconds(30)
        );
        DispatchOfferEntity offer2 = DispatchOfferEntity.createPending(
                "offer-2", orderId, rider2Id, Instant.now(), Instant.now().plusSeconds(30)
        );

        when(userRepository.findByIdForUpdate(riderId)).thenReturn(Optional.of(r1Entity));
        when(userRepository.findByIdForUpdate(rider2Id)).thenReturn(Optional.of(r2Entity));
        when(dispatchOfferRepository.findById("offer-1")).thenReturn(Optional.of(offer1));
        when(dispatchOfferRepository.findById("offer-2")).thenReturn(Optional.of(offer2));
        when(orderAssignmentRepository.countActiveAssignmentsForRider(any())).thenReturn(0L);

        AtomicInteger pkInserts = new AtomicInteger(0);
        when(orderAssignmentRepository.insertIfAbsent(eq(orderId), any(), any()))
                .thenAnswer(inv -> pkInserts.getAndIncrement() == 0 ? 1 : 0);
        lenient().when(orderRepository.assignRiderIfReadyAndUnassigned(eq(orderId), any(), any())).thenReturn(1);
        lenient().when(dispatchOfferRepository.markAcceptedIfPendingAndNotExpired(any(), any(), any())).thenReturn(1);

        CountDownLatch readyLatch = new CountDownLatch(2);
        CountDownLatch startLatch = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);

        List<Future<Object>> futures = new ArrayList<>();
        futures.add(pool.submit(() -> {
            readyLatch.countDown();
            startLatch.await();
            try {
                return dispatchService.acceptOffer(riderId, "offer-1", new ActorPrincipal(riderId, Role.RIDER));
            } catch (ApiException ex) {
                return ex;
            }
        }));
        futures.add(pool.submit(() -> {
            readyLatch.countDown();
            startLatch.await();
            try {
                return dispatchService.acceptOffer(rider2Id, "offer-2", new ActorPrincipal(rider2Id, Role.RIDER));
            } catch (ApiException ex) {
                return ex;
            }
        }));

        assertTrue(readyLatch.await(5, TimeUnit.SECONDS));
        startLatch.countDown();

        int wins = 0;
        int conflicts = 0;
        for (Future<Object> f : futures) {
            Object result = f.get(5, TimeUnit.SECONDS);
            if (result instanceof AcceptOfferResponse) {
                wins++;
            } else if (result instanceof ApiException ex && ex.getStatus() == HttpStatus.CONFLICT) {
                conflicts++;
            }
        }
        pool.shutdownNow();

        assertEquals(1, wins);
        assertEquals(1, conflicts);
    }

    @Test
    void riderCapacityCapEnforced() {
        UserEntity riderEntity = new UserEntity(riderId, Role.RIDER, 2, Instant.now());
        DispatchOfferEntity offer = DispatchOfferEntity.createPending(
                "offer-cap", "order-cap", riderId, Instant.now(), Instant.now().plusSeconds(30)
        );
        when(userRepository.findByIdForUpdate(riderId)).thenReturn(Optional.of(riderEntity));
        when(dispatchOfferRepository.findById("offer-cap")).thenReturn(Optional.of(offer));
        when(orderAssignmentRepository.countActiveAssignmentsForRider(riderId)).thenReturn(2L);

        ApiException ex = assertThrows(ApiException.class, () ->
                dispatchService.acceptOffer(riderId, "offer-cap", new ActorPrincipal(riderId, Role.RIDER))
        );
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        assertEquals("RIDER_CAPACITY_EXCEEDED", ex.getCode());
        verify(orderAssignmentRepository, never()).insertIfAbsent(any(), any(), any());
    }

    @Test
    void etaCalculationCoversEnRouteDeliveredAndCancelled() {
        // ~5 km apart -> ~12 minutes at 25 km/h
        Long enRouteEta = TrackingServiceImpl.computeEtaSeconds(
                OrderStatus.PICKED_UP, 12.9716, 77.5946, 13.0166, 77.5946
        );
        assertNotNull(enRouteEta);
        assertTrue(enRouteEta >= 60L);

        // Very close -> floored at 60 seconds
        Long closeEta = TrackingServiceImpl.computeEtaSeconds(
                OrderStatus.PICKED_UP, 12.9716, 77.5946, 12.9717, 77.5946
        );
        assertEquals(60L, closeEta);

        assertEquals(0L, TrackingServiceImpl.computeEtaSeconds(
                OrderStatus.DELIVERED, 12.9716, 77.5946, 13.0166, 77.5946
        ));
        assertNull(TrackingServiceImpl.computeEtaSeconds(
                OrderStatus.CANCELLED, 12.9716, 77.5946, 13.0166, 77.5946
        ));
        assertNull(TrackingServiceImpl.computeEtaSeconds(
                OrderStatus.READY, null, null, 13.0166, 77.5946
        ));
    }

    private static String signWebhook(long timestamp, byte[] rawBody) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(WEBHOOK_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        mac.update(Long.toString(timestamp).getBytes(StandardCharsets.UTF_8));
        mac.update((byte) '.');
        String hex = HexFormat.of().formatHex(mac.doFinal(rawBody));
        return "t=" + timestamp + ",v1=" + hex;
    }
}
