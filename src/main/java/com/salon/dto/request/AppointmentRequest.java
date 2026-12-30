package com.salon.dto.request;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.salon.enums.AppointmentStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.LocalDateTime;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record AppointmentRequest(
    @Positive
    long customerId,
    @Positive
    long serviceId,
    @Positive
    long staffId,
    @NotNull
    LocalDateTime starts,
    @NotNull
     AppointmentStatus status
) {}
