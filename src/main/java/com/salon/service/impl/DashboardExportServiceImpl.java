package com.salon.service.impl;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.salon.dto.request.ReportFilter;
import com.salon.exception.BusinessException;
import com.salon.service.DashboardExportService;
import com.salon.service.ExcelExportService;
import com.salon.service.PdfExportService;
import com.salon.service.ReportService;
import java.io.ByteArrayOutputStream;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class DashboardExportServiceImpl implements DashboardExportService {

    private final ReportService reportService;
    private final ExcelExportService excelExportService;
    private final PdfExportService pdfExportService;
    public static final Set<String> CURRENCY_COLUMNS = Set.of(
        "gross",
        "invoice_discounts",
        "item_discounts",
        "service_gst",
        "amount",
        "price",
        "net",
        "discount",
        "share",
        "gst",
        "revenue",
        "sales",
        "collected",
        "expenses",
        "billed",
        "due",
        "total",
        "paid"
    );

    // Preserve typed numbers and timestamps when projecting records into dynamic spreadsheet columns.
    private List<Map<String, Object>> projectRows(
        List<? extends Record> data
    ) throws ReflectiveOperationException {
        var result = new ArrayList<Map<String, Object>>();
        if (data.isEmpty()) {
            return result;
        }
        var columns = data.getFirst().getClass().getRecordComponents();
        for (var record : data) {
            var row = new LinkedHashMap<String, Object>();
            for (var column : columns) {
                row.put(
                    PropertyNamingStrategies.SnakeCaseStrategy.INSTANCE.translate(column.getName()),
                    column.getAccessor().invoke(record)
                );
            }
            result.add(row);
        }
        return result;
    }

    public ResponseEntity<byte[]> pdf(ReportFilter filter, Set<String> sections) throws Exception {
        var allowed = Set.of("summary", "staff", "invoices", "payments", "expenses");
        BusinessException.check(sections == null || allowed.containsAll(sections), "Unknown report section");
        var report = reportService.businessReport(filter);
        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .header(
                "Content-Disposition",
                "attachment; filename=\"dashboard-" + report.startDate() + "-" + report.endDate() + ".pdf\""
            )
            .contentType(MediaType.APPLICATION_PDF)
            .body(pdfExportService.write(report, sections == null ? allowed : sections));
    }

    public ResponseEntity<byte[]> exportDashboard(String format, ReportFilter filter) throws Exception {
        if ("pdf".equals(format)) return pdf(filter, null);
        BusinessException.check(filter.staffId() == null, "Export covers the entire salon");
        var snapshot = reportService.loadSnapshot(filter, true);
        var shop = snapshot.shop();
        var start = snapshot.period().from();
        var end = snapshot.period().to();
        var zone = snapshot.period().zone();
        var dashboard = snapshot.data();
        var sheets = new LinkedHashMap<String, List<Map<String, Object>>>();
        sheets.put("Business Summary", projectRows(List.of(dashboard.summary())));
        sheets.put("Staff Performance", projectRows(dashboard.staff()));
        sheets.put("Staff Service Details", projectRows(dashboard.services()));
        sheets.put("Sales Details", projectRows(dashboard.sales()));
        sheets.put("Payment Summary", projectRows(dashboard.payments()));
        sheets.put("Expense Summary", projectRows(dashboard.expenses()));
        sheets.put(
            "Outstanding Payments",
            projectRows(
                dashboard
                    .sales()
                    .stream()
                    .filter(sale -> sale.due().signum() > 0)
                    .toList()
            )
        );

        String generated =
            "Generated " +
            ZonedDateTime.now(zone).format(
                DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm z", Locale.ENGLISH)
            );
        String title =
            shop.name() +
            " • Dashboard " +
            start +
            " to " +
            end +
            " • " +
            Objects.toString(shop.address(), "") +
            " • " +
            shop.mobile();
        var output = new ByteArrayOutputStream();
        try {
            excelExportService.write(output, title, generated, zone, sheets);
        } catch (Exception exception) {
            log.error("Export failed for {}: {}", format, exception.getClass().getName());
            throw exception;
        }
        return ResponseEntity.ok()
            .header(
                "Content-Disposition",
                "attachment; filename=\"dashboard-" + start + "-" + end + ".xlsx" + "\""
            )
            .contentType(
                MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
            )
            .body(output.toByteArray());
    }
}
