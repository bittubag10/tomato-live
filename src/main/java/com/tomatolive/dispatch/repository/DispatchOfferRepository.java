package com.tomatolive.dispatch.repository;

import com.tomatolive.dispatch.domain.OfferStatus;
import com.tomatolive.dispatch.entity.DispatchOfferEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface DispatchOfferRepository extends JpaRepository<DispatchOfferEntity, String> {

    List<DispatchOfferEntity> findByRiderIdAndStatusAndExpiresAtAfterOrderByCreatedAtAsc(
            String riderId,
            OfferStatus status,
            Instant now
    );

    List<DispatchOfferEntity> findByOrderId(String orderId);

    boolean existsByOrderIdAndStatusAndExpiresAtAfter(String orderId, OfferStatus status, Instant now);

    List<DispatchOfferEntity> findByStatusAndExpiresAtLessThanEqual(OfferStatus status, Instant now);

    @Modifying
    @Query("UPDATE DispatchOfferEntity o SET o.status = 'EXPIRED' " +
            "WHERE o.offerId = :offerId AND o.status = 'PENDING'")
    int markExpiredIfPending(@Param("offerId") String offerId);

    @Modifying
    @Query("UPDATE DispatchOfferEntity o SET o.status = 'ACCEPTED' " +
            "WHERE o.offerId = :offerId AND o.riderId = :riderId AND o.status = 'PENDING' AND o.expiresAt > :now")
    int markAcceptedIfPendingAndNotExpired(
            @Param("offerId") String offerId,
            @Param("riderId") String riderId,
            @Param("now") Instant now
    );

    @Modifying
    @Query("UPDATE DispatchOfferEntity o SET o.status = 'EXPIRED' " +
            "WHERE o.orderId = :orderId AND o.offerId <> :winningOfferId AND o.status = 'PENDING'")
    int expireOtherPendingOffers(
            @Param("orderId") String orderId,
            @Param("winningOfferId") String winningOfferId
    );
}
