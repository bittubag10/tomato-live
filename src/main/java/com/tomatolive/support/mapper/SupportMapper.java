package com.tomatolive.support.mapper;

import com.tomatolive.orders.dto.response.OrderResponse;
import com.tomatolive.support.dto.response.OrderContextSummary;
import com.tomatolive.support.dto.response.SupportAskResponse;
import org.springframework.stereotype.Component;

@Component
public class SupportMapper {

    public OrderContextSummary toOrderContext(OrderResponse order) {
        if (order == null) {
            return null;
        }
        return new OrderContextSummary(
                order.id(),
                order.status(),
                order.paymentStatus(),
                order.riderId(),
                order.total(),
                order.updatedAt()
        );
    }

    public SupportAskResponse toResponse(String answer, String mode, OrderContextSummary context) {
        return new SupportAskResponse(answer, mode, context);
    }
}
