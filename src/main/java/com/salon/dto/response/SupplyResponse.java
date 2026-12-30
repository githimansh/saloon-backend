package com.salon.dto.response;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.math.BigDecimal;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record SupplyResponse(
    Long id,
    Long salonId,
    String name,
    BigDecimal price,
    int stock,
    int threshold,
    boolean archived
) {}
