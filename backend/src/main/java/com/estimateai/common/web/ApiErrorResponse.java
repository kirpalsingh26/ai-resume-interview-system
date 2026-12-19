package com.estimateai.common.web;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiErrorResponse(
        boolean success,
        ErrorBody error,
        Instant timestamp
) {
    public record ErrorBody(String code, String message, Map<String, Object> details) {}

    public static ApiErrorResponse of(String code, String message, Map<String, Object> details) {
        return new ApiErrorResponse(false, new ErrorBody(code, message, details == null ? Map.of() : details), Instant.now());
    }
}
