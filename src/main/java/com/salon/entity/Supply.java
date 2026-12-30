package com.salon.entity;

import java.math.BigDecimal;

public record Supply(
    Long id,
    Long salonId,
    String name,
    BigDecimal price,
    int stock,
    int threshold,
    boolean archived
) {}
