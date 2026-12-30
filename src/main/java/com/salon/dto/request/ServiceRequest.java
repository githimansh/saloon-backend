package com.salon.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

public record ServiceRequest(
    @NotBlank @Size(max = 100)
     String name,
    @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2)
     BigDecimal price,
    @JsonProperty("component_ids") @Size(max = 50)
     List<@Positive @NotNull Long> componentIds
) {}
