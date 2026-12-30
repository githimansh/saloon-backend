package com.salon.controller;

import static com.salon.exception.BusinessException.check;

import com.salon.dto.request.ReportFilter;
import com.salon.dto.response.BusinessReport;
import com.salon.dto.response.DashboardResponse;
import com.salon.service.DashboardExportService;
import com.salon.service.ReportService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import java.time.LocalDate;
import java.util.Set;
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
@RequestMapping("/salon/dashboard")
public class DashboardController {

    private final ReportService reportService;
    private final DashboardExportService dashboardExportService;

    @GetMapping("/report")
    public ResponseEntity<BusinessReport> report(
        @RequestParam LocalDate startDate,
        @RequestParam LocalDate endDate
    ) {
        return ResponseEntity.ok(
            reportService.businessReport(new ReportFilter(startDate, endDate, null, null, null))
        );
    }

    @GetMapping
    public ResponseEntity<DashboardResponse> getDashboard(
        @RequestParam(required = false) @Positive Long staffId,
        @RequestParam(required = false) LocalDate fromDate,
        @RequestParam(required = false) LocalDate toDate,
        @RequestParam(required = false) @Min(0) @Max(1000000) Integer page,
        @RequestParam(required = false) @Min(1) @Max(500) Integer size
    ) {
        return ResponseEntity.ok(
            reportService.loadSnapshot(new ReportFilter(fromDate, toDate, staffId, page, size), false).data()
        );
    }

    @GetMapping("/export/{format:excel|pdf}")
    public ResponseEntity<byte[]> exportDashboard(
        @PathVariable String format,
        @RequestParam(required = false) LocalDate fromDate,
        @RequestParam(required = false) LocalDate toDate,
        @RequestParam(required = false) LocalDate startDate,
        @RequestParam(required = false) LocalDate endDate,
        @RequestParam(required = false) Set<String> sections,
        @RequestParam(required = false) Long staffId
    ) throws Exception {
        if (startDate != null || endDate != null) {
            check(
                startDate != null && endDate != null && fromDate == null && toDate == null,
                "Select a complete date range"
            );
            fromDate = startDate;
            toDate = endDate;
        }
        if ("pdf".equals(format)) return dashboardExportService.pdf(
            new ReportFilter(fromDate, toDate, staffId, null, null),
            sections
        );
        return dashboardExportService.exportDashboard(
            format,
            new ReportFilter(fromDate, toDate, staffId, null, null)
        );
    }
}
