package com.salon.exception;

public final class ResourceNotFoundException extends BusinessException {

    public ResourceNotFoundException(String message) {
        super(404, "NOT_FOUND", message);
    }
}
