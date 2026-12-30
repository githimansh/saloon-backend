package com.salon.controller;

import com.salon.dto.request.StaffRequest;
import com.salon.dto.request.UpdateStaffStatusRequest;
import com.salon.dto.response.StaffResponse;
import com.salon.service.StaffService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/salon/staff")
@RequiredArgsConstructor
@Validated
public class StaffController {

    private final StaffService staffService;

    @GetMapping
    public ResponseEntity<List<StaffResponse>> searchStaff(
        @RequestParam(defaultValue = "") @Size(max = 300) String search,
        @RequestParam(defaultValue = "0") @Min(0) @Max(1000000) int page,
        @RequestParam(defaultValue = "50") @Min(1) @Max(500) int size,
        @RequestParam(defaultValue = "false") boolean active
    ) {
        return ResponseEntity.ok(staffService.searchStaff(search, page, size, active));
    }

    @PostMapping
    public ResponseEntity<StaffResponse> createStaff(@Valid @RequestBody StaffRequest request) {
        return ResponseEntity.ok(staffService.createStaff(request));
    }

    @PutMapping("/{staffId}")
    public ResponseEntity<StaffResponse> updateStaff(
        @PathVariable @Positive long staffId,
        @Valid @RequestBody StaffRequest request
    ) {
        return ResponseEntity.ok(staffService.updateStaff(staffId, request));
    }

    @GetMapping("/{staffId}")
    public ResponseEntity<StaffResponse> getStaffById(@PathVariable @Positive long staffId) {
        return ResponseEntity.ok(staffService.getStaffById(staffId));
    }

    @PatchMapping("/{staffId}/status")
    public ResponseEntity<StaffResponse> updateStaffStatus(
        @PathVariable @Positive long staffId,
        @Valid @RequestBody UpdateStaffStatusRequest request
    ) {
        return ResponseEntity.ok(staffService.updateStaffStatus(staffId, request));
    }
}
