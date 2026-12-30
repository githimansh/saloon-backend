package com.salon.service.impl;

import static com.salon.exception.BusinessException.check;
import static com.salon.exception.BusinessException.found;
import static com.salon.security.Session.salonId;

import com.salon.dto.request.ReportFilter;
import com.salon.dto.response.BusinessReport;
import com.salon.dto.response.DashboardResponse;
import com.salon.dto.response.ServedCustomerResponse;
import com.salon.dto.response.ServiceDetailResponse;
import com.salon.dto.response.StaffPerformanceResponse;
import com.salon.entity.PeriodFilter;
import com.salon.entity.ReportSalon;
import com.salon.entity.ReportSnapshot;
import com.salon.repository.ReportExpenseRepository;
import com.salon.repository.ReportPaymentRepository;
import com.salon.repository.ReportRepository;
import com.salon.service.ReportService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReportServiceImpl implements ReportService {

    private static final int MAX_REPORT_ROWS = 10_000;
    private static final int DEFAULT_PAGE_SIZE = 50;

    private final ReportRepository reportRepository;

    private final ReportExpenseRepository expenseGroups;
    private final ReportPaymentRepository paymentGroups;

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public BusinessReport businessReport(ReportFilter filter) {
        check(
            filter.staffId() == null && filter.page() == null && filter.size() == null,
            "Select a whole salon report"
        );
        var salon = reportRepository.getReportSalon(true);
        var period = resolvePeriod(filter, salon);
        var start = period.from().atStartOfDay(period.zone()).toOffsetDateTime();
        var until = period.to().plusDays(1).atStartOfDay(period.zone()).toOffsetDateTime();
        var s = reportRepository.getSummary(period);
        var staff = enforceRowLimit(reportRepository.getStaffPerformance(period))
            .stream()
            .sorted(
                Comparator.comparing(StaffPerformanceResponse::revenue)
                    .reversed()
                    .thenComparing(StaffPerformanceResponse::fullName)
            )
            .toList();
        var invoices = enforceRowLimit(reportRepository.getReportInvoices(period));
        var payments = paymentGroups.grouped(salonId(), start, until);
        var expenses = expenseGroups.grouped(salonId(), start, until);
        BigDecimal applied = BigDecimal.ZERO,
            products = BigDecimal.ZERO,
            billed = BigDecimal.ZERO,
            tax = BigDecimal.ZERO;
        for (var row : invoices) {
            if ("Cancelled".equals(row.status())) continue;
            verify(row.net(), row.itemNet(), "invoice lines");
            products = products.add(row.productNet());
            verify(row.total(), row.net().add(row.gst()), "invoice GST");
            verify(row.total(), row.paid().add(row.due()), "payment ledger");
            billed = billed.add(row.total());
            applied = applied.add(row.paid());
            tax = tax.add(row.gst());
        }
        verify(
            s.revenue(),
            s.gross().subtract(s.itemDiscounts()).subtract(s.invoiceDiscounts()),
            "service discounts"
        );
        verify(
            s.revenue(),
            staff.stream().map(StaffPerformanceResponse::revenue).reduce(BigDecimal.ZERO, BigDecimal::add),
            "staff"
        );
        verify(s.sales(), s.revenue().add(products), "service and product sales");
        verify(s.billed(), billed, "billed sales");
        verify(s.billed(), s.sales().add(tax), "taxable sales");
        verify(s.gst(), tax, "GST");
        verify(s.due(), billed.subtract(applied), "outstanding");
        verify(
            s.collected(),
            payments.stream().map(BusinessReport.Group::amount).reduce(BigDecimal.ZERO, BigDecimal::add),
            "collections"
        );
        verify(
            s.expenses(),
            expenses.stream().map(BusinessReport.Group::amount).reduce(BigDecimal.ZERO, BigDecimal::add),
            "expenses"
        );
        return new BusinessReport(
            salon,
            period.from(),
            period.to(),
            OffsetDateTime.now(period.zone()),
            s,
            s.revenue().subtract(s.expenses()),
            applied,
            products,
            staff,
            invoices,
            payments,
            expenses
        );
    }

    private void verify(BigDecimal actual, BigDecimal expected, String label) {
        check(
            actual.compareTo(expected) == 0,
            "Report reconciliation failed for " + label + ". Check the underlying records."
        );
    }

    private PeriodFilter resolvePeriod(ReportFilter filter, ReportSalon shop) {
        ZoneId zone = ZoneId.of(shop.zone());
        var start = filter.fromDate() == null ? LocalDate.now(zone) : filter.fromDate();
        var end = filter.toDate() == null ? start : filter.toDate();
        check(!end.isBefore(start) && end.isBefore(start.plusDays(366)), "Select 1 to 366 days");
        int page = filter.page() == null ? 0 : filter.page();
        // Fetch one extra row to detect truncation for unpaged API clients.
        int defaultSize = filter.page() == null ? MAX_REPORT_ROWS + 1 : DEFAULT_PAGE_SIZE;
        int size = filter.size() == null ? defaultSize : filter.size();
        check(
            page >= 0 && page <= 1000000 && size > 0 && (filter.size() == null || size <= 500),
            "Invalid page"
        );
        if (filter.staffId() != null) {
            check(filter.staffId() > 0, "Staff ID must be positive");
            found(reportRepository.hasStaff(filter.staffId()));
        }
        return new PeriodFilter(start, end, zone, filter.staffId(), size, (long) page * size);
    }

    private <T> List<T> enforceRowLimit(List<T> rows) {
        check(rows.size() <= MAX_REPORT_ROWS, "Over 10,000 rows. Paginate or shorten the date range.");
        return rows;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ReportSnapshot loadSnapshot(ReportFilter filter, boolean export) {
        var shop = reportRepository.getReportSalon(export);
        var dateRange = resolvePeriod(filter, shop);
        return new ReportSnapshot(
            shop,
            dateRange,
            new DashboardResponse(
                reportRepository.getSummary(dateRange),
                enforceRowLimit(reportRepository.getStaffPerformance(dateRange)),
                enforceRowLimit(reportRepository.getStaffServices(dateRange)),
                export ? List.of() : enforceRowLimit(reportRepository.getStaffCustomers(dateRange)),
                enforceRowLimit(reportRepository.getSales(dateRange)),
                enforceRowLimit(reportRepository.getPayments(dateRange)),
                enforceRowLimit(reportRepository.getExpenses(dateRange)),
                export ? List.of() : enforceRowLimit(reportRepository.getLowStock(dateRange))
            )
        );
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public List<ServiceDetailResponse> getStaffServices(ReportFilter filter) {
        return enforceRowLimit(
            reportRepository.getStaffServices(resolvePeriod(filter, reportRepository.getReportSalon(false)))
        );
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public List<ServedCustomerResponse> getStaffCustomers(ReportFilter filter) {
        return enforceRowLimit(
            reportRepository.getStaffCustomers(resolvePeriod(filter, reportRepository.getReportSalon(false)))
        );
    }
}
