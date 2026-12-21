package com.tomatolive.dispatch.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "order_assignments")
public class OrderAssignmentEntity {

    @Id
    @Column(name = "order_id", length = 64, nullable = false)
    private String orderId;

    @Column(name = "rider_id", length = 64, nullable = false)
    private String riderId;

    @Column(name = "assigned_at", nullable = false)
    private Instant assignedAt;

    protected OrderAssignmentEntity() {
    }

    public String getOrderId() {
        return orderId;
    }

    public String getRiderId() {
        return riderId;
    }

    public Instant getAssignedAt() {
        return assignedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        OrderAssignmentEntity that = (OrderAssignmentEntity) o;
        return orderId != null && Objects.equals(orderId, that.orderId);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
