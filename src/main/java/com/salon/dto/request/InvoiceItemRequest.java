package com.salon.dto.request;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.salon.enums.InvoiceItemType;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record InvoiceItemRequest(
    @NotNull InvoiceItemType kind,
    @Positive long itemId,
    @Positive Long staffId,
    @Min(1) @Max(1000) int quantity,
    @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal discount
) {}
