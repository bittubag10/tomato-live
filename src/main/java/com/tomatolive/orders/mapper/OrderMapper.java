package com.tomatolive.orders.mapper;

import com.tomatolive.orders.dto.response.OrderResponse;
import com.tomatolive.orders.entity.OrderEntity;
import org.springframework.stereotype.Component;

@Component
public class OrderMapper {

    public OrderResponse toResponse(OrderEntity entity) {
        return new OrderResponse(
                entity.getId(),
                entity.getCustomerId(),
                entity.getRestaurantId(),
                entity.getRiderId(),
                entity.getStatus(),
                entity.getPaymentStatus(),
                entity.getTotal(),
                entity.getDestLat(),
                entity.getDestLng(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
