package com.salon.dto.request;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.salon.enums.PaymentMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record CreateInvoiceRequest(
    @NotNull UUID requestId,
    @Positive Long customerId,
    @Valid CustomerRequest customer,
    @NotEmpty @Size(max = 100) List<@Valid @NotNull InvoiceItemRequest> items,
    @NotNull @PositiveOrZero @Digits(integer = 14, fraction = 2) BigDecimal discount,
    @NotNull @PositiveOrZero @Digits(integer = 14, fraction = 2) BigDecimal paid,
    @NotNull PaymentMethod method
) {}
