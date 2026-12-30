package com.salon.dto.response;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.time.OffsetDateTime;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record InventoryMovementResponse(
    Long id,
    Long salonId,
    Long productId,
    int quantity,
    String reason,
    OffsetDateTime createdAt,
    String movementType,
    String referenceType,
    Long referenceId,
    Long createdBy,
    String name
) {}
