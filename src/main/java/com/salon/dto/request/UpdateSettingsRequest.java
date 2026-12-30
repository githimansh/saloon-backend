package com.salon.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record UpdateSettingsRequest(
    @NotBlank @Size(max = 100) String name,
    @Size(max = 300) String address,
    @NotNull @Size(max = 400000) String logo,
    @NotNull @PositiveOrZero @DecimalMax("100") @Digits(integer = 3, fraction = 2) BigDecimal gst,
    @NotBlank @Pattern(regexp = "[A-Za-z0-9]{1,12}") String prefix,
    @NotBlank String zone,
    @Pattern(regexp = "|[0-9]{10}") String mobile,
    @Pattern(regexp = "|[A-Z0-9]{15}") String gstin,
    @Size(max = 500) String website,
    @Size(max = 500) String instagram,
    @Size(max = 500) String facebook,
    @Size(max = 500) String social,
    @Size(max = 400000) String signature,
    @Size(max = 3000) String terms
) {}
