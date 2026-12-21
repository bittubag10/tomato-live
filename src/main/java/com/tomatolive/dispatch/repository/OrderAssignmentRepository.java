package com.tomatolive.dispatch.repository;

import com.tomatolive.dispatch.entity.OrderAssignmentEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;

public interface OrderAssignmentRepository extends JpaRepository<OrderAssignmentEntity, String> {

    @Modifying
    @Query(
            value = "INSERT INTO order_assignments (order_id, rider_id, assigned_at) " +
                    "VALUES (:orderId, :riderId, :assignedAt) ON CONFLICT (order_id) DO NOTHING",
            nativeQuery = true
    )
    int insertIfAbsent(
            @Param("orderId") String orderId,
            @Param("riderId") String riderId,
            @Param("assignedAt") Instant assignedAt
    );

    @Query(
            value = "SELECT COUNT(*) FROM order_assignments oa " +
                    "JOIN orders o ON o.id = oa.order_id " +
                    "WHERE oa.rider_id = :riderId AND o.status NOT IN ('DELIVERED', 'CANCELLED')",
            nativeQuery = true
    )
    long countActiveAssignmentsForRider(@Param("riderId") String riderId);
}
