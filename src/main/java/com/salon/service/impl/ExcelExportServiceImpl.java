package com.salon.service.impl;

import static com.salon.service.impl.DashboardExportServiceImpl.CURRENCY_COLUMNS;

import com.salon.service.ExcelExportService;
import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.springframework.stereotype.Service;

@Service
public class ExcelExportServiceImpl implements ExcelExportService {

    public void write(
        OutputStream output,
        String title,
        String generated,
        ZoneId zone,
        Map<String, List<Map<String, Object>>> sheets
    ) throws IOException {
        try (var book = new SXSSFWorkbook(100)) {
            book.setCompressTempFiles(true);
            var bold = book.createFont();
            bold.setBold(true);
            bold.setColor(IndexedColors.WHITE.getIndex());
            var header = book.createCellStyle();
            header.setFont(bold);
            header.setFillForegroundColor(IndexedColors.TEAL.getIndex());
            header.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            var currency = book.createCellStyle();
            currency.setDataFormat(book.createDataFormat().getFormat("\"₹\" #,##0.00"));
            var date = book.createCellStyle();
            date.setDataFormat(book.createDataFormat().getFormat("dd-mmm-yyyy hh:mm"));
            for (var entry : sheets.entrySet()) {
                var sheet = book.createSheet(entry.getKey());
                sheet.createFreezePane(0, 3);
                sheet.createRow(0).createCell(0).setCellValue(title);
                sheet.createRow(1).createCell(0).setCellValue(generated);
                var rows = entry.getValue();
                if (rows.isEmpty()) {
                    sheet.createRow(2).createCell(0).setCellValue("No records");
                    sheet.setColumnWidth(0, 5000);
                    continue;
                }
                var keys = new ArrayList<>(rows.getFirst().keySet());
                var heading = sheet.createRow(2);

                var sums = new BigDecimal[keys.size()];
                Arrays.fill(sums, BigDecimal.ZERO);
                for (int columnIndex = 0; columnIndex < keys.size(); columnIndex++) {
                    var headingCell = heading.createCell(columnIndex);
                    headingCell.setCellStyle(header);
                    headingCell.setCellValue(keys.get(columnIndex).replace('_', ' '));
                    sheet.setColumnWidth(columnIndex, Math.max(20, keys.get(columnIndex).length() + 4) * 256);
                }
                for (int rowIndex = 0; rowIndex < rows.size(); rowIndex++) {
                    var row = sheet.createRow(rowIndex + 3);
                    for (int columnIndex = 0; columnIndex < keys.size(); columnIndex++) {
                        var key = keys.get(columnIndex);
                        var value = rows.get(rowIndex).get(key);
                        var cell = row.createCell(columnIndex);
                        if (value instanceof Number number) {
                            var amount = new BigDecimal(number.toString());
                            sums[columnIndex] = sums[columnIndex].add(amount);
                            // POI numeric cells take doubles. Only convert at the spreadsheet output boundary.
                            cell.setCellValue(amount.doubleValue());
                            if (CURRENCY_COLUMNS.contains(key)) {
                                cell.setCellStyle(currency);
                            }
                        } else if (value instanceof OffsetDateTime timestamp) {
                            cell.setCellValue(timestamp.atZoneSameInstant(zone).toLocalDateTime());
                            cell.setCellStyle(date);
                        } else {
                            cell.setCellValue(Objects.toString(value, ""));
                        }
                    }
                }
                if (!entry.getKey().equals("Business Summary")) {
                    var totals = sheet.createRow(rows.size() + 3);
                    var label = totals.createCell(0);
                    label.setCellValue("Total");
                    label.setCellStyle(header);
                    for (int columnIndex = 1; columnIndex < keys.size(); columnIndex++) {
                        var key = keys.get(columnIndex);
                        if (key.equals("customers")) {
                            sums[columnIndex] = new BigDecimal(
                                sheets.get("Business Summary").getFirst().get("customers").toString()
                            );
                        }
                        if (
                            (CURRENCY_COLUMNS.contains(key) && !key.equals("price")) ||
                            Set.of("services", "customers", "quantity").contains(key)
                        ) {
                            var cell = totals.createCell(columnIndex);
                            cell.setCellValue(sums[columnIndex].doubleValue());
                            if (CURRENCY_COLUMNS.contains(key)) {
                                cell.setCellStyle(currency);
                            }
                        }
                    }
                }
            }
            book.write(output);
        }
    }
}
