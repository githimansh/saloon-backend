package com.salon.dto.response;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record ServiceDetailResponse(
    OffsetDateTime createdAt,
    String number,
    Long customerId,
    String customer,
    Long staffId,
    String staffName,
    String name,
    int quantity,
    BigDecimal price,
    BigDecimal discount,
    BigDecimal share,
    BigDecimal net,
    BigDecimal serviceGst
) {}
