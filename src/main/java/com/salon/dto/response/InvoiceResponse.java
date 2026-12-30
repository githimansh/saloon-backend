package com.salon.dto.response;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.salon.enums.InvoiceStatus;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record InvoiceResponse(
    Long id,
    Long salonId,
    String number,
    UUID requestId,
    Long customerId,
    String customer,
    String mobile,
    String address,
    Long services,
    InvoiceStatus status,
    OffsetDateTime createdAt,
    BigDecimal discount,
    BigDecimal net,
    BigDecimal gst,
    BigDecimal total,
    BigDecimal paid,
    BigDecimal due
) {}
