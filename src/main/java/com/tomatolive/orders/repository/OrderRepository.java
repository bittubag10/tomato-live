package com.tomatolive.orders.repository;

import com.tomatolive.orders.domain.OrderStatus;
import com.tomatolive.orders.entity.OrderEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<OrderEntity, String> {

    Optional<OrderEntity> findByIdempotencyKey(String idempotencyKey);

    List<OrderEntity> findByStatusAndRiderIdIsNull(OrderStatus status);

    List<OrderEntity> findByRiderIdAndStatusNotIn(String riderId, Collection<OrderStatus> statuses);

    @Modifying
    @Query("UPDATE OrderEntity o SET o.riderId = :riderId, o.updatedAt = :now " +
            "WHERE o.id = :orderId AND o.riderId IS NULL AND o.status = 'READY'")
    int assignRiderIfReadyAndUnassigned(
            @Param("orderId") String orderId,
            @Param("riderId") String riderId,
            @Param("now") Instant now
    );
}
