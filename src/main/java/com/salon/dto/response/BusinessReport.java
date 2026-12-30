package com.salon.dto.response;

import com.salon.entity.ReportSalon;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

public record BusinessReport(
    ReportSalon salon,
    LocalDate startDate,
    LocalDate endDate,
    OffsetDateTime generated,
    DashboardSummaryResponse summary,
    BigDecimal income,
    BigDecimal applied,
    BigDecimal productRevenue,
    List<StaffPerformanceResponse> staff,
    List<Invoice> invoices,
    List<Group> payments,
    List<Group> expenses
) {
    public record Invoice(
        String number,
        OffsetDateTime createdAt,
        String customer,
        String mobile,
        long services,
        BigDecimal itemNet,
        BigDecimal productNet,
        BigDecimal net,
        BigDecimal gst,
        BigDecimal total,
        BigDecimal paid,
        BigDecimal due,
        String status
    ) {}

    public record Group(String label, long transactions, BigDecimal amount) {}
}
