package com.salon.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SalonOwnerRequest(
    @NotBlank @Size(max = 100) String name,
    @NotNull @Pattern(regexp = "[0-9]{10}") String mobile,
    String password,
    @NotNull Boolean active
) {}
