package com.salon.controller;

import com.salon.dto.request.ReportFilter;
import com.salon.dto.response.DashboardResponse;
import com.salon.dto.response.ServedCustomerResponse;
import com.salon.dto.response.ServiceDetailResponse;
import com.salon.service.ReportService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequiredArgsConstructor
@RequestMapping("/salon/reports/staff-performance")
public class ReportController {

    private final ReportService reportService;

    @GetMapping({ "", "/{pathStaffId}" })
    public ResponseEntity<DashboardResponse> getStaffPerformance(
        @PathVariable(required = false) @Positive Long pathStaffId,
        @RequestParam(required = false) @Positive Long staffId,
        @RequestParam(required = false) LocalDate fromDate,
        @RequestParam(required = false) LocalDate toDate,
        @RequestParam(required = false) @Min(0) @Max(1000000) Integer page,
        @RequestParam(required = false) @Min(1) @Max(500) Integer size
    ) {
        return ResponseEntity.ok(
            reportService
                .loadSnapshot(
                    new ReportFilter(
                        fromDate,
                        toDate,
                        pathStaffId == null ? staffId : pathStaffId,
                        page,
                        size
                    ),
                    false
                )
                .data()
        );
    }

    @GetMapping("/{pathStaffId}/services")
    public ResponseEntity<List<ServiceDetailResponse>> getStaffServices(
        @PathVariable @Positive Long pathStaffId,
        @RequestParam(required = false) LocalDate fromDate,
        @RequestParam(required = false) LocalDate toDate,
        @RequestParam(required = false) @Min(0) @Max(1000000) Integer page,
        @RequestParam(required = false) @Min(1) @Max(500) Integer size
    ) {
        return ResponseEntity.ok(
            reportService.getStaffServices(new ReportFilter(fromDate, toDate, pathStaffId, page, size))
        );
    }

    @GetMapping("/{pathStaffId}/customers")
    public ResponseEntity<List<ServedCustomerResponse>> getStaffCustomers(
        @PathVariable @Positive Long pathStaffId,
        @RequestParam(required = false) LocalDate fromDate,
        @RequestParam(required = false) LocalDate toDate,
        @RequestParam(required = false) @Min(0) @Max(1000000) Integer page,
        @RequestParam(required = false) @Min(1) @Max(500) Integer size
    ) {
        return ResponseEntity.ok(
            reportService.getStaffCustomers(new ReportFilter(fromDate, toDate, pathStaffId, page, size))
        );
    }
}
