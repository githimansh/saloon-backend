package com.salon.service.impl;

import static com.salon.exception.BusinessException.found;

import com.salon.dto.request.StaffRequest;
import com.salon.dto.request.UpdateStaffStatusRequest;
import com.salon.dto.response.StaffResponse;
import com.salon.entity.Staff;
import com.salon.exception.ResourceNotFoundException;
import com.salon.repository.StaffRepository;
import com.salon.service.StaffService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class StaffServiceImpl implements StaffService {

    private final StaffRepository staffRepository;

    @Override
    @Transactional(readOnly = true)
    public List<StaffResponse> searchStaff(String search, int page, int size, boolean active) {
        return staffRepository
            .searchStaff(search, page, size, active)
            .stream()
            .map(this::toResponse)
            .toList();
    }

    @Override
    @Transactional
    public StaffResponse createStaff(StaffRequest request) {
        long staffId = staffRepository.createStaff(request);
        return getStaffById(staffId);
    }

    @Override
    @Transactional
    public StaffResponse updateStaff(long staffId, StaffRequest request) {
        found(staffRepository.updateStaff(staffId, request));
        return getStaffById(staffId);
    }

    @Override
    @Transactional(readOnly = true)
    public StaffResponse getStaffById(long staffId) {
        return staffRepository
            .findStaffById(staffId)
            .map(this::toResponse)
            .orElseThrow(() -> new ResourceNotFoundException("Staff member unavailable"));
    }

    @Override
    @Transactional
    public StaffResponse updateStaffStatus(long staffId, UpdateStaffStatusRequest request) {
        found(staffRepository.updateStaffStatus(staffId, request));
        return getStaffById(staffId);
    }

    private StaffResponse toResponse(Staff staff) {
        return new StaffResponse(
            staff.id(),
            staff.salonId(),
            staff.fullName(),
            staff.mobileNumber(),
            staff.address(),
            staff.specialization(),
            staff.joiningDate(),
            staff.status(),
            staff.createdAt(),
            staff.updatedAt()
        );
    }
}
