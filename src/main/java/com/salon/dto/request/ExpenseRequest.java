package com.salon.dto.request;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record ExpenseRequest(
    @NotBlank @Size(max = 100) String name,
    @NotNull @Positive @Digits(integer = 10, fraction = 2) BigDecimal amount
) {}
