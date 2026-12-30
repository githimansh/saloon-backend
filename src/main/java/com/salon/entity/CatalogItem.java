package com.salon.entity;

import java.math.BigDecimal;

public record CatalogItem(
    long id,
    String name,
     BigDecimal price
    ) {}
