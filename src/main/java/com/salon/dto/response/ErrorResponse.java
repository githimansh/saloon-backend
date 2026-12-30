package com.salon.dto.response;

import java.time.Instant;

public record ErrorResponse(boolean success, String message, String errorCode, Instant timestamp) {
    public static ErrorResponse of(String code, String message) {
        return new ErrorResponse(false, message, code, Instant.now());
    }
}
