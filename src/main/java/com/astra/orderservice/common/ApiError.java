package com.astra.orderservice.common;

import java.time.Instant;
import java.util.Map;

/**
 * Uniform error body. {@code fieldErrors} is present only for validation failures;
 * null fields are omitted by the global Jackson non_null setting.
 */
public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> fieldErrors) {

    public static ApiError of(int status, String error, String message, String path) {
        return new ApiError(Instant.now(), status, error, message, path, null);
    }

    public static ApiError validation(int status, String error, String message, String path,
            Map<String, String> fieldErrors) {
        return new ApiError(Instant.now(), status, error, message, path, fieldErrors);
    }
}
