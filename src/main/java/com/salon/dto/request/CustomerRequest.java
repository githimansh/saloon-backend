package com.salon.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CustomerRequest(
    @NotBlank @Size(max = 100) String name,
    @NotBlank @Pattern(regexp = "[0-9]{10}") String mobile,
    @Size(max = 300) String address
) {}
