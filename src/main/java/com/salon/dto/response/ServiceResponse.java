package com.salon.dto.response;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.math.BigDecimal;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record ServiceResponse(
    Long id,
    Long salonId,
    String name,
    BigDecimal price,
    boolean archived,
    String components,
    String included
) {}
