package com.salon.dto.response;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record SalesReportResponse(
    OffsetDateTime createdAt,
    String number,
    String customer,
    BigDecimal net,
    BigDecimal gst,
    BigDecimal total,
    BigDecimal paid,
    BigDecimal due
) {}
