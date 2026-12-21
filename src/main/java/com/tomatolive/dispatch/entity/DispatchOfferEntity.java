package com.tomatolive.dispatch.entity;

import com.tomatolive.dispatch.domain.OfferStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "dispatch_offers")
public class DispatchOfferEntity {

    @Id
    @Column(name = "offer_id", length = 64, nullable = false)
    private String offerId;

    @Column(name = "order_id", length = 64, nullable = false)
    private String orderId;

    @Column(name = "rider_id", length = 64, nullable = false)
    private String riderId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 32, nullable = false)
    private OfferStatus status;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected DispatchOfferEntity() {
    }

    public static DispatchOfferEntity createPending(
            String offerId,
            String orderId,
            String riderId,
            Instant now,
            Instant expiresAt
    ) {
        DispatchOfferEntity entity = new DispatchOfferEntity();
        entity.offerId = Objects.requireNonNull(offerId, "offerId must not be null");
        entity.orderId = Objects.requireNonNull(orderId, "orderId must not be null");
        entity.riderId = Objects.requireNonNull(riderId, "riderId must not be null");
        entity.status = OfferStatus.PENDING;
        entity.createdAt = Objects.requireNonNull(now, "now must not be null");
        entity.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt must not be null");
        return entity;
    }

    public String getOfferId() {
        return offerId;
    }

    public String getOrderId() {
        return orderId;
    }

    public String getRiderId() {
        return riderId;
    }

    public OfferStatus getStatus() {
        return status;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        DispatchOfferEntity that = (DispatchOfferEntity) o;
        return offerId != null && Objects.equals(offerId, that.offerId);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
