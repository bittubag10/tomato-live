package com.tomatolive.support.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SupportAskRequest(
        @NotBlank(message = "question must not be blank")
        @Size(max = 1000, message = "question must be at most 1000 characters")
        String question,

        @JsonProperty("order_id")
        @Pattern(
                regexp = "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$",
                message = "order_id must be a valid UUID"
        )
        String orderId
) {
}
