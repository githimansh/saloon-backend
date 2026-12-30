package com.salon.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CancelInvoiceRequest(
    @NotBlank
    @Size(max = 250)
    String reason
) {}
