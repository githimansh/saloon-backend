package com.salon.service.impl;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.ColumnText;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfWriter;
import com.salon.dto.response.BusinessReport;
import com.salon.service.PdfExportService;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class PdfExportServiceImpl implements PdfExportService {

    public byte[] write(BusinessReport report, Set<String> sections) throws Exception {
        try (var stream = getClass().getResourceAsStream("/NotoSans.ttf")) {
            var base = BaseFont.createFont(
                "NotoSans.ttf",
                BaseFont.IDENTITY_H,
                BaseFont.EMBEDDED,
                false,
                stream.readAllBytes(),
                null
            );
            return new Layout(report, base).render(sections);
        }
    }

    // Each PDF owns its writer, font metrics, number formatter and page event.
    private static final class Layout extends PdfPageEventHelper {

        private final BusinessReport report;
        private final BaseFont base;
        private final boolean compact;
        private final Document doc = new Document(PageSize.A4, 30, 30, 30, 34);
        private final DecimalFormat money = new DecimalFormat(
            "#,##0.00",
            DecimalFormatSymbols.getInstance(Locale.ENGLISH)
        );
        private final String generated;
        private final ZoneId zone;
        private static final Color GREY = new Color(238, 238, 238);

        private Layout(BusinessReport report, BaseFont base) {
            this.report = report;
            compact = report.invoices().size() + report.staff().size() + report.expenses().size() <= 5;
            this.base = base;
            zone = ZoneId.of(report.salon().zone());
            generated = report
                .generated()
                .atZoneSameInstant(zone)
                .format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm:ss z", Locale.ENGLISH));
        }

        private Font font(float size, boolean bold) {
            return new Font(base, size, bold ? Font.BOLD : Font.NORMAL, Color.BLACK);
        }

        private PdfPCell cell(String text, float size, boolean bold, boolean right, Color fill) {
            var cell = new PdfPCell(new Phrase(text == null ? "—" : text, font(size, bold)));
            cell.setHorizontalAlignment(right ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT);
            cell.setBorder(Rectangle.BOTTOM);
            cell.setBorderColor(new Color(206, 206, 206));
            cell.setBorderWidth(.35f);
            cell.setLeading(0, 1.28f);
            cell.setPadding(2.6f);
            cell.setPaddingTop(compact ? 1f : 2.6f);
            cell.setPaddingBottom(compact ? 1.9f : 3.5f);
            cell.setBackgroundColor(fill);
            return cell;
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            var canvas = writer.getDirectContent();
            var name = report.salon().name().replaceAll("\\s+", " ");
            float size = Math.min(7, 245 / Math.max(1, base.getWidthPoint(name, 1)));
            ColumnText.showTextAligned(
                canvas,
                Element.ALIGN_LEFT,
                new Phrase(name, font(size, true)),
                30,
                22,
                0
            );
            ColumnText.showTextAligned(
                canvas,
                Element.ALIGN_LEFT,
                new Phrase("Confidential business report", font(7, false)),
                30,
                12,
                0
            );
            ColumnText.showTextAligned(
                canvas,
                Element.ALIGN_RIGHT,
                new Phrase(
                    "Generated " + generated + "    |    Page " + writer.getPageNumber(),
                    font(7, false)
                ),
                565,
                14,
                0
            );
        }

        private void header() throws Exception {
            var shop = report.salon();
            var header = new PdfPTable(new float[] { 76, 24 });
            header.setWidthPercentage(100);
            var details = new PdfPCell();
            details.setBorder(Rectangle.BOTTOM);
            details.setPaddingBottom(8);
            details.addElement(new Paragraph(shop.name(), font(16, true)));
            for (String text : new String[] {
                shop.mobile(),
                shop.address(),
                shop.gstin() == null || shop.gstin().isBlank() ? null : "GSTIN " + shop.gstin(),
            }) {
                if (text != null && !text.isBlank()) details.addElement(new Paragraph(text, font(9, false)));
            }
            header.addCell(details);
            var logo = new PdfPCell();
            logo.setBorder(Rectangle.BOTTOM);
            if (shop.logo() != null && !shop.logo().isBlank()) {
                var image = Image.getInstance(
                    Base64.getDecoder().decode(shop.logo().substring(shop.logo().indexOf(',') + 1))
                );
                image.scaleToFit(110, 53);
                image.setAlignment(Element.ALIGN_RIGHT);
                logo.addElement(image);
            }
            header.addCell(logo);
            doc.add(header);
            doc.add(new Paragraph("Business Performance Report", font(14, true)));
            var date = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);
            doc.add(
                new Paragraph(
                    date.format(report.startDate()) +
                        " – " +
                        date.format(report.endDate()) +
                        "     |     Generated " +
                        generated +
                        "     |     INR",
                    font(8, false)
                )
            );
        }

        private PdfPTable table(String title, float[] widths, String labels, String numeric) {
            var t = new PdfPTable(widths);
            t.setWidthPercentage(100);
            t.setSpacingBefore(compact ? 5 : 9);
            t.setHeaderRows(2);
            t.setSplitRows(false);
            var heading = cell(title, 10, true, false, null);
            heading.setColspan(widths.length);
            heading.setBorder(Rectangle.NO_BORDER);
            t.addCell(heading);
            var names = labels.split("\\|");
            for (int i = 0; i < names.length; i++) t.addCell(
                cell(names[i], names.length > 6 ? 7 : 8, true, numeric.charAt(i) == 'R', GREY)
            );
            return t;
        }

        private void row(PdfPTable t, boolean bold, Object... values) {
            for (Object value : values) {
                String text =
                    value instanceof BigDecimal amount
                        ? money.format(amount)
                        : value == null
                          ? "—"
                          : value.toString();
                t.addCell(
                    cell(
                        text,
                        values.length > 6 ? 7 : 8.5f,
                        bold,
                        value instanceof Number,
                        bold ? new Color(246, 246, 246) : null
                    )
                );
            }
        }

        private void note(String text) throws Exception {
            doc.add(new Paragraph(text, font(7.5f, false)));
        }

        private void summary(boolean profit) throws Exception {
            var s = report.summary();
            var t = table(
                profit ? "Business Profit Summary" : "Executive Summary",
                new float[] { 68, 32 },
                profit ? "Particulars|Amount" : "Particulars|Amount / Count",
                "LR"
            );
            if (!profit) {
                row(t, false, "Total Customers", s.customers());
                row(t, false, "Total Services", s.services());
                row(t, false, "Gross Service Sales", s.gross());
                row(t, false, "Line Discounts", s.itemDiscounts());
                row(t, false, "Bill Discounts", s.invoiceDiscounts());
            }
            row(t, true, "Net Service Revenue (excluding GST)", s.revenue());
            if (!profit) {
                if (report.productRevenue().signum() != 0) row(
                    t,
                    false,
                    "Legacy Product Revenue (excluding GST)",
                    report.productRevenue()
                );
                if (report.productRevenue().signum() != 0) {
                    row(t, false, "Service GST", s.serviceGst());
                    row(t, false, "Legacy Product GST", s.gst().subtract(s.serviceGst()));
                }
                row(t, false, "GST Collected (tax on billed sales)", s.gst());
                row(t, true, "Total Billed Amount (including GST)", s.billed());
                row(t, false, "Total Amount Collected (net receipts in period)", s.collected());
                row(t, false, "Payments applied to selected invoices to date", report.applied());
                row(t, true, "Total Outstanding Due", s.due());
            }
            row(t, false, "Total Expenses", s.expenses());
            row(t, true, "Net Business Income", report.income());
            t.setKeepTogether(true);
            doc.add(t);
            note(
                profit
                    ? "Income after recorded operating expenses. Additional costs may reduce final accounting profit."
                    : "Receipts include older dues and refunds by payment date. Due is billed less payments applied to these invoices to date. GST is shown once, on the invoice basis."
            );
        }

        private void staff() throws Exception {
            var t = table(
                "Staff Performance",
                new float[] { 29, 13, 12, 16, 14, 16 },
                "Staff Name|Customers|Services|Gross Sales|Discount|Net Revenue",
                "LRRRRR"
            );
            for (var p : report.staff())
                row(
                    t,
                    false,
                    p.fullName(),
                    p.customers(),
                    p.services(),
                    p.gross(),
                    p.itemDiscounts().add(p.invoiceDiscounts()),
                    p.revenue()
                );
            var s = report.summary();
            row(
                t,
                true,
                "Total (unique customers)",
                s.customers(),
                s.services(),
                s.gross(),
                s.itemDiscounts().add(s.invoiceDiscounts()),
                s.revenue()
            );
            doc.add(t);
        }

        private void invoices() throws Exception {
            var t = table(
                "Sales and Invoice Details",
                new float[] { 9, 10, 13, 9, 7, 10, 7, 9, 9, 8, 9 },
                "Invoice No.|Date & Time|Customer|Mobile|Services|Taxable Amount|GST|Total|Paid|Due|Status",
                "LLLLRRRRRRL"
            );
            var stamp = DateTimeFormatter.ofPattern("dd MMM yy\nHH:mm", Locale.ENGLISH);
            for (var r : report.invoices()) {
                row(
                    t,
                    false,
                    r.number(),
                    stamp.format(r.createdAt().atZoneSameInstant(zone)),
                    r.customer(),
                    r.mobile(),
                    r.services(),
                    r.net(),
                    r.gst(),
                    r.total(),
                    r.paid(),
                    r.due(),
                    r.status()
                );
            }
            var s = report.summary();
            row(
                t,
                true,
                "Grand Total",
                "",
                "",
                "",
                s.services(),
                s.sales(),
                s.gst(),
                s.billed(),
                report.applied(),
                s.due(),
                ""
            );
            doc.add(t);
            note(
                "Pending indicates an unpaid balance. Cancelled invoices are shown for reference and excluded from totals."
            );
        }

        private void payments() throws Exception {
            var t = table(
                "Payment Summary",
                new float[] { 46, 24, 30 },
                "Payment Method|Transactions|Amount",
                "LRR"
            );
            long count = 0;
            for (String method : List.of("Cash", "UPI", "Card", "Bank Transfer", "Other")) {
                var group = report
                    .payments()
                    .stream()
                    .filter(p -> p.label().equals(method))
                    .findFirst()
                    .orElse(new BusinessReport.Group(method, 0, BigDecimal.ZERO));
                row(t, false, method, group.transactions(), group.amount());
                count += group.transactions();
            }
            row(t, true, "Total Collected", count, report.summary().collected());
            doc.add(t);
        }

        private void expenses() throws Exception {
            var t = table(
                "Expense Summary",
                new float[] { 42, 32, 26 },
                "Expense Category|Description|Amount",
                "LLR"
            );
            for (var expense : report.expenses())
                row(
                    t,
                    false,
                    expense.label(),
                    expense.transactions() == 1 ? "1 entry" : expense.transactions() + " entries",
                    expense.amount()
                );
            row(t, true, "Total Expenses", "", report.summary().expenses());
            doc.add(t);
        }

        private byte[] render(Set<String> sections) throws Exception {
            var out = new ByteArrayOutputStream();
            var writer = PdfWriter.getInstance(doc, out);
            writer.setPageEvent(this);
            doc.addTitle("Business Performance Report");
            doc.open();
            try {
                header();
                summary(false);
                if (sections.contains("staff")) staff();
                if (sections.contains("invoices")) invoices();
                if (sections.contains("payments")) payments();
                if (sections.contains("expenses")) expenses();
                summary(true);
            } finally {
                doc.close();
            }
            return out.toByteArray();
        }
    }
}
