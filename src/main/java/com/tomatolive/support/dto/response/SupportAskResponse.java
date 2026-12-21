package com.tomatolive.support.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record SupportAskResponse(
        String answer,
        String mode,
        @JsonProperty("order_context") OrderContextSummary orderContext
) {
}
