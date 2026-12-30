package com.salon.exception;

import lombok.Getter;

@Getter
public class BusinessException extends RuntimeException {

    private final int status;
    private final String code;

    public BusinessException(int status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public static void check(boolean condition, String reason) {
        if (!condition) {
            throw new BusinessException(400, "INVALID_REQUEST", reason);
        }
    }

    public static void found(boolean condition) {
        if (!condition) {
            throw new ResourceNotFoundException("Record unavailable");
        }
    }
}
