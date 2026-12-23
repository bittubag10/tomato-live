package com.tomatolive.orders.domain;

import com.tomatolive.common.error.ApiException;
import org.springframework.stereotype.Component;

@Component
public class OrderStateMachine {

    public void validateTransition(OrderStatus current, OrderStatus target, PaymentStatus paymentStatus) {
        if (current == null || target == null) {
            throw ApiException.conflict("ILLEGAL_STATE_TRANSITION", "Order status transition cannot be null");
        }
        if (current == target) {
            String hint = current == OrderStatus.ACCEPTED
                    ? " (auto-accepted on payment confirmation); next valid transition is READY or CANCELLED"
                    : "";
            throw ApiException.conflict(
                    "ILLEGAL_STATE_TRANSITION",
                    "Order is already in status " + current + hint
            );
        }

        boolean allowed = switch (current) {
            case PLACED -> (target == OrderStatus.ACCEPTED && paymentStatus == PaymentStatus.PAID)
                    || target == OrderStatus.CANCELLED;
            case ACCEPTED -> target == OrderStatus.READY || target == OrderStatus.CANCELLED;
            case READY -> target == OrderStatus.PICKED_UP;
            case PICKED_UP -> target == OrderStatus.DELIVERED;
            case DELIVERED, CANCELLED -> false;
        };

        if (!allowed) {
            throw ApiException.conflict(
                    "ILLEGAL_STATE_TRANSITION",
                    "Cannot transition order from " + current + " to " + target
                            + (current == OrderStatus.PLACED && target == OrderStatus.ACCEPTED
                            ? " while payment_status is " + paymentStatus : "")
            );
        }
    }
}
