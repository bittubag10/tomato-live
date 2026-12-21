package com.tomatolive.common.error;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(
        Instant timestamp,
        String path,
        int status,
        String error,
        String code,
        String message,
        Map<String, Object> details
) {
    public static ApiError of(
            String path,
            int status,
            String error,
            String code,
            String message,
            Map<String, Object> details
    ) {
        return new ApiError(Instant.now(), path, status, error, code, message, details);
    }
}
