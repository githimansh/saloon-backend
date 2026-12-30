package com.salon.dto.response;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.salon.enums.InvoiceItemType;
import java.math.BigDecimal;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record InvoiceItemResponse(
    Long id,
    Long salonId,
    Long invoiceId,
    InvoiceItemType kind,
    Long itemId,
    String name,
    Long staffId,
    String staffName,
    int quantity,
    BigDecimal price,
    BigDecimal discount,
    BigDecimal share,
    BigDecimal net
) {}
