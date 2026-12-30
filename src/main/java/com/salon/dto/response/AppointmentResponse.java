package com.salon.dto.response;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.salon.enums.AppointmentStatus;
import java.time.OffsetDateTime;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record AppointmentResponse(
    Long id,
    Long salonId,
    Long customerId,
    Long serviceId,
    Long staffId,
    OffsetDateTime starts,
    AppointmentStatus status,
    String customer,
    String service,
    String staff
) {}
