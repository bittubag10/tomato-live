package com.tomatolive.support.service.impl;

import com.tomatolive.auth.domain.ActorPrincipal;
import com.tomatolive.common.error.ApiException;
import com.tomatolive.dispatch.domain.OfferStatus;
import com.tomatolive.dispatch.repository.DispatchOfferRepository;
import com.tomatolive.orders.domain.OrderStatus;
import com.tomatolive.orders.domain.PaymentStatus;
import com.tomatolive.orders.dto.response.OrderResponse;
import com.tomatolive.orders.service.OrderService;
import com.tomatolive.support.dto.request.SupportAskRequest;
import com.tomatolive.support.dto.response.OrderContextSummary;
import com.tomatolive.support.dto.response.SupportAskResponse;
import com.tomatolive.support.mapper.SupportMapper;
import com.tomatolive.support.service.SupportService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;
import java.util.Optional;

@Service
public class SupportServiceImpl implements SupportService {

    private final OrderService orderService;
    private final DispatchOfferRepository dispatchOfferRepository;
    private final SupportLlmClient llmClient;
    private final SupportMapper supportMapper;

    public SupportServiceImpl(
            OrderService orderService,
            DispatchOfferRepository dispatchOfferRepository,
            SupportLlmClient llmClient,
            SupportMapper supportMapper
    ) {
        this.orderService = orderService;
        this.dispatchOfferRepository = dispatchOfferRepository;
        this.llmClient = llmClient;
        this.supportMapper = supportMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public SupportAskResponse ask(SupportAskRequest request, ActorPrincipal principal) {
        if (principal == null) {
            throw ApiException.unauthorized("UNAUTHORIZED", "Authentication is required");
        }

        String question = request.question().trim();
        OrderContextSummary context = null;
        boolean pendingDispatchOffer = false;

        if (request.orderId() != null && !request.orderId().isBlank()) {
            OrderResponse order = orderService.getOrder(request.orderId().trim(), principal);
            context = supportMapper.toOrderContext(order);
            if (order.status() == OrderStatus.READY && order.riderId() == null) {
                pendingDispatchOffer = dispatchOfferRepository.existsByOrderIdAndStatusAndExpiresAtAfter(
                        order.id(),
                        OfferStatus.PENDING,
                        Instant.now()
                );
            }
        }

        Optional<String> llmAnswer = llmClient.ask(question, context, pendingDispatchOffer);
        if (llmAnswer.isPresent()) {
            return supportMapper.toResponse(llmAnswer.get(), "llm", context);
        }

        String fallbackAnswer = buildDeterministicAnswer(question, context, pendingDispatchOffer);
        return supportMapper.toResponse(fallbackAnswer, "fallback", context);
    }

    private static String buildDeterministicAnswer(
            String question,
            OrderContextSummary context,
            boolean pendingDispatchOffer
    ) {
        String lower = question.toLowerCase(Locale.ROOT);
        boolean asksCancelOrRefund = lower.contains("cancel") || lower.contains("refund");
        boolean asksPayment = lower.contains("pay") || lower.contains("paid") || lower.contains("charge");
        boolean asksDispatchOrRider = lower.contains("rider") || lower.contains("dispatch")
                || lower.contains("delay") || lower.contains("late") || lower.contains("driver");

        if (context == null) {
            if (asksCancelOrRefund) {
                return "Orders can be cancelled only while in PLACED or ACCEPTED status. "
                        + "Once an order reaches READY, PICKED_UP, or DELIVERED, cancellation is not permitted. "
                        + "Provide an order_id to check your specific order's current eligibility.";
            }
            if (asksDispatchOrRider) {
                return "Once an order is marked READY by the restaurant, our dispatch queue offers it to nearby online riders "
                        + "with a 30-second acceptance window and automatic failover. Provide an order_id to check live assignment status.";
            }
            if (asksPayment) {
                return "Orders start with payment_status=PENDING and transition to PAID (and ACCEPTED if PLACED) "
                        + "once a verified payment webhook is processed. Provide an order_id to check its payment_status.";
            }
            return "I can help with order status, payment status, rider dispatch progress, and cancellation policy. "
                    + "Include an order_id for verified details on a specific order.";
        }

        StringBuilder answer = new StringBuilder();
        answer.append("Order ").append(context.orderId())
                .append(" is currently ").append(context.status())
                .append(" with payment_status=").append(context.paymentStatus())
                .append(" (total=").append(context.total()).append(").");

        if (context.riderId() != null) {
            answer.append(" Assigned rider_id: ").append(context.riderId()).append(".");
        } else if (context.status() == OrderStatus.READY) {
            answer.append(pendingDispatchOffer
                    ? " A dispatch offer is currently pending for a nearby online rider (30s acceptance window)."
                    : " No rider is assigned yet; the order is awaiting an eligible online rider in the dispatch queue.");
        }

        if (asksCancelOrRefund) {
            if (context.status() == OrderStatus.PLACED || context.status() == OrderStatus.ACCEPTED) {
                answer.append(" This order is currently eligible for cancellation via POST /api/orders/")
                        .append(context.orderId()).append("/status with {\"status\": \"CANCELLED\"}.");
            } else {
                answer.append(" Cancellation is not permitted because the order is already in ")
                        .append(context.status()).append(" status.");
            }
        } else if (asksPayment && context.paymentStatus() == PaymentStatus.PENDING) {
            answer.append(" Payment is still PENDING awaiting a verified payment.succeeded webhook.");
        }

        return answer.toString();
    }
}
