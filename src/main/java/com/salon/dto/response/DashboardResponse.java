package com.salon.dto.response;

import java.util.List;

public record DashboardResponse(
    DashboardSummaryResponse summary,
    List<StaffPerformanceResponse> staff,
    List<ServiceDetailResponse> services,
    List<ServedCustomerResponse> customers,
    List<SalesReportResponse> sales,
    List<PaymentReportResponse> payments,
    List<ExpenseReportResponse> expenses,
    List<LowStockResponse> low
) {}
