package com.tomatolive.dispatch.service;

import com.tomatolive.auth.domain.ActorPrincipal;
import com.tomatolive.dispatch.dto.response.AcceptOfferResponse;
import com.tomatolive.dispatch.dto.response.RiderOffersResponse;

public interface DispatchService {

    RiderOffersResponse listActiveOffers(String riderId, ActorPrincipal principal);

    AcceptOfferResponse acceptOffer(String riderId, String offerId, ActorPrincipal principal);

    void offerNextRider(String orderId);

    void expireOverdueOffersAndRequeue();

    void dispatchPendingReadyOrders();
}
