package com.salon.dto.response;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.salon.enums.StaffStatus;
import java.math.BigDecimal;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record StaffPerformanceResponse(
    long id,
    String fullName,
    StaffStatus status,
    long customers,
    long services,
    BigDecimal revenue,
    BigDecimal gross,
    BigDecimal itemDiscounts,
    BigDecimal invoiceDiscounts,
    BigDecimal serviceGst
) {}
