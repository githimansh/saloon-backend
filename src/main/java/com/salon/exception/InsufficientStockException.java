package com.salon.exception;

public final class InsufficientStockException extends BusinessException {

    public InsufficientStockException() {
        super(400, "INSUFFICIENT_STOCK", "Product unavailable or insufficient stock");
    }
}
