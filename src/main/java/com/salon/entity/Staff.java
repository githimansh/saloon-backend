package com.salon.entity;

import com.salon.enums.StaffStatus;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public record Staff(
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
