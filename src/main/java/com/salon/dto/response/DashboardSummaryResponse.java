package com.salon.dto.response;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.math.BigDecimal;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record DashboardSummaryResponse(
    long customers,
    long services,
    BigDecimal revenue,
    BigDecimal gross,
    BigDecimal itemDiscounts,
    BigDecimal invoiceDiscounts,
    BigDecimal serviceGst,
    BigDecimal sales,
    BigDecimal gst,
    BigDecimal billed,
    BigDecimal collected,
    BigDecimal expenses,
    BigDecimal due
) {}
