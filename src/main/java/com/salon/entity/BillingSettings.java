package com.salon.entity;

import java.math.BigDecimal;

public record BillingSettings(
    String prefix,
    BigDecimal gst
) {}
