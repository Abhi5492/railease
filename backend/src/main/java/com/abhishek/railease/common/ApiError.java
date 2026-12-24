package com.abhishek.railease.common;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.Map;

/**
 * The ONE shape every error response has, so the frontend handles errors in one place:
 *
 *   { "code": "VALIDATION_FAILED", "message": "Request has invalid fields",
 *     "fields": { "name": "must not be blank" }, "timestamp": "..." }
 *
 * 'code' is for programs (stable), 'message' is for humans (may change).
 * 'fields' only appears for validation errors (@JsonInclude NON_NULL hides it otherwise).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(
        String code,
        String message,
        Map<String, String> fields,
        Instant timestamp
) {
    public static ApiError of(String code, String message) {
        return new ApiError(code, message, null, Instant.now());
    }

    public static ApiError withFields(String code, String message, Map<String, String> fields) {
        return new ApiError(code, message, fields, Instant.now());
    }
}
