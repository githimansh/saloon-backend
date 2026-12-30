package com.salon.entity;

import com.salon.dto.response.DashboardResponse;

public record ReportSnapshot(
    ReportSalon shop,
     PeriodFilter period,
     DashboardResponse data
    ) {}
