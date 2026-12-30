package com.salon.dto.request;

import com.salon.enums.StaffStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateStaffStatusRequest(@NotNull StaffStatus status) {}
