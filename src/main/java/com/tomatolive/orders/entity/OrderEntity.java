package com.tomatolive.orders.entity;

import com.tomatolive.orders.domain.OrderStatus;
import com.tomatolive.orders.domain.PaymentStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "orders")
public class OrderEntity {

    @Id
    @Column(name = "id", length = 64, nullable = false)
    private String id;

    @Column(name = "customer_id", length = 64, nullable = false)
    private String customerId;

    @Column(name = "restaurant_id", length = 64, nullable = false)
    private String restaurantId;

    @Column(name = "rider_id", length = 64)
    private String riderId;

    @Column(name = "idempotency_key", length = 128, nullable = false, unique = true)
    private String idempotencyKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 32, nullable = false)
    private OrderStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", length = 32, nullable = false)
    private PaymentStatus paymentStatus;

    @Column(name = "total", precision = 12, scale = 2, nullable = false)
    private BigDecimal total;

    @Column(name = "dest_lat", nullable = false)
    private double destLat;

    @Column(name = "dest_lng", nullable = false)
    private double destLng;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected OrderEntity() {
    }

    public static OrderEntity create(
            String id,
            String customerId,
            String restaurantId,
            String idempotencyKey,
            BigDecimal total,
            double destLat,
            double destLng,
            Instant now
    ) {
        OrderEntity order = new OrderEntity();
        order.id = Objects.requireNonNull(id, "id must not be null");
        order.customerId = Objects.requireNonNull(customerId, "customerId must not be null");
        order.restaurantId = Objects.requireNonNull(restaurantId, "restaurantId must not be null");
        order.idempotencyKey = Objects.requireNonNull(idempotencyKey, "idempotencyKey must not be null");
        order.status = OrderStatus.PLACED;
        order.paymentStatus = PaymentStatus.PENDING;
        order.total = Objects.requireNonNull(total, "total must not be null");
        order.destLat = destLat;
        order.destLng = destLng;
        order.createdAt = Objects.requireNonNull(now, "now must not be null");
        order.updatedAt = now;
        return order;
    }

    public String getId() {
        return id;
    }

    public String getCustomerId() {
        return customerId;
    }

    public String getRestaurantId() {
        return restaurantId;
    }

    public String getRiderId() {
        return riderId;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public PaymentStatus getPaymentStatus() {
        return paymentStatus;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public double getDestLat() {
        return destLat;
    }

    public double getDestLng() {
        return destLng;
    }

    public long getVersion() {
        return version;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void applyStatus(OrderStatus targetStatus, Instant now) {
        this.status = Objects.requireNonNull(targetStatus, "targetStatus must not be null");
        this.updatedAt = Objects.requireNonNull(now, "now must not be null");
    }

    public void markPaidAndAcceptIfPlaced(Instant now) {
        this.paymentStatus = PaymentStatus.PAID;
        if (this.status == OrderStatus.PLACED) {
            this.status = OrderStatus.ACCEPTED;
        }
        this.updatedAt = Objects.requireNonNull(now, "now must not be null");
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        OrderEntity that = (OrderEntity) o;
        return id != null && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
