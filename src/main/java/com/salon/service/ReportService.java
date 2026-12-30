package com.salon.service;

import com.salon.dto.request.ReportFilter;
import com.salon.dto.response.DashboardResponse;
import com.salon.dto.response.ServedCustomerResponse;
import com.salon.dto.response.ServiceDetailResponse;
import com.salon.entity.PeriodFilter;
import com.salon.entity.ReportSalon;
import com.salon.entity.ReportSnapshot;
import com.salon.repository.ReportRepository;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

public interface ReportService {
    com.salon.dto.response.BusinessReport businessReport(ReportFilter filter);
    ReportSnapshot loadSnapshot(ReportFilter filter, boolean export);

    List<ServiceDetailResponse> getStaffServices(ReportFilter filter);

    List<ServedCustomerResponse> getStaffCustomers(ReportFilter filter);
}
