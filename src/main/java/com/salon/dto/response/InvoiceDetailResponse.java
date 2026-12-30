package com.salon.dto.response;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import java.util.List;

public record InvoiceDetailResponse(
    @JsonUnwrapped InvoiceResponse invoice,
    List<InvoiceItemResponse> items
) {}
