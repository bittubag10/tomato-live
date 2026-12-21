package com.tomatolive.dispatch.dto.response;

import java.util.List;

public record RiderOffersResponse(
        List<RiderOfferItemResponse> offers
) {
}
