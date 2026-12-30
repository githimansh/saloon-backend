package com.salon.dto.response;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record ExpenseResponse(
    Long id,
    Long salonId,
    String name,
    BigDecimal amount,
    OffsetDateTime createdAt
) {}
