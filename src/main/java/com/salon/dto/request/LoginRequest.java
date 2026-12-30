package com.salon.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record LoginRequest(
    @NotNull @Pattern(regexp = "[0-9]{10}") String mobile,
    @NotBlank @Size(max = 72) String password
) {}
