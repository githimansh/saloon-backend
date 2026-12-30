package com.salon.dto.response;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.salon.enums.StaffStatus;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record StaffResponse(
    Long id,
    Long salonId,
    String fullName,
    String mobileNumber,
    String address,
    String specialization,
    LocalDate joiningDate,
    StaffStatus status,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {}
