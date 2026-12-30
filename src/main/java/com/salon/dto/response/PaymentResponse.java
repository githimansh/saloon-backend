package com.salon.dto.response;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.salon.enums.PaymentMethod;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record PaymentResponse(
    Long id,
    Long salonId,
    Long invoiceId,
    PaymentMethod method,
    BigDecimal amount,
    OffsetDateTime createdAt,
    String transactionType,
    String number
) {}
