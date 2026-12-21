package com.tomatolive.dispatch.mapper;

import com.tomatolive.dispatch.dto.response.AcceptOfferResponse;
import com.tomatolive.dispatch.dto.response.RiderOfferItemResponse;
import com.tomatolive.dispatch.dto.response.RiderOffersResponse;
import com.tomatolive.dispatch.entity.DispatchOfferEntity;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

@Component
public class DispatchMapper {

    public RiderOfferItemResponse toOfferItem(DispatchOfferEntity entity) {
        return new RiderOfferItemResponse(entity.getOfferId(), entity.getOrderId());
    }

    public RiderOffersResponse toOffersResponse(List<DispatchOfferEntity> entities) {
        List<RiderOfferItemResponse> items = entities.stream()
                .map(this::toOfferItem)
                .toList();
        return new RiderOffersResponse(items);
    }

    public AcceptOfferResponse toAcceptOfferResponse(
            String offerId,
            String orderId,
            String riderId,
            Instant assignedAt
    ) {
        return new AcceptOfferResponse(offerId, orderId, riderId, "ACCEPTED", assignedAt);
    }
}
