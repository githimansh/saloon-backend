package com.salon.service;

import com.salon.dto.request.StaffRequest;
import com.salon.dto.request.UpdateStaffStatusRequest;
import com.salon.dto.response.StaffResponse;
import java.util.List;

public interface StaffService {
    List<StaffResponse> searchStaff(String search, int page, int size, boolean active);

    StaffResponse createStaff(StaffRequest request);

    StaffResponse updateStaff(long staffId, StaffRequest request);

    StaffResponse getStaffById(long staffId);

    StaffResponse updateStaffStatus(long staffId, UpdateStaffStatusRequest request);
}
