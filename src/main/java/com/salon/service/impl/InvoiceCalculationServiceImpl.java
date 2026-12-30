package com.salon.service.impl;

import static com.salon.exception.BusinessException.check;

import com.salon.dto.request.CreateInvoiceRequest;
import com.salon.entity.CatalogItem;
import com.salon.entity.InvoiceTotals;
import com.salon.entity.PricedInvoiceItem;
import com.salon.enums.InvoiceItemType;
import com.salon.service.InvoiceCalculationService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class InvoiceCalculationServiceImpl implements InvoiceCalculationService {

    public InvoiceTotals calculateTotals(
        CreateInvoiceRequest request,
        BigDecimal gstRate,
        Map<Long, CatalogItem> staff,
        Map<Long, CatalogItem> services
    ) {
        var lineSubtotals = new ArrayList<BigDecimal>();
        var catalog = new ArrayList<CatalogItem>();
        for (var line : request.items()) {
            check(
                line.kind() == InvoiceItemType.SERVICE &&
                    line.staffId() != null &&
                    staff.containsKey(line.staffId()),
                "Assign active staff to each service"
            );
            var item = services.get(line.itemId());
            check(item != null, "Item unavailable");
            catalog.add(item);
            lineSubtotals.add(
                item.price().multiply(BigDecimal.valueOf(line.quantity())).subtract(line.discount())
            );
        }
        var discountShares = allocateDiscount(lineSubtotals, request.discount());
        var lines = new ArrayList<PricedInvoiceItem>();
        var net = BigDecimal.ZERO;
        for (int index = 0; index < request.items().size(); index++) {
            var line = request.items().get(index);
            var amount = lineSubtotals.get(index).subtract(discountShares.get(index));
            net = net.add(amount);
            lines.add(
                new PricedInvoiceItem(
                    line,
                    catalog.get(index),
                    line.staffId() == null ? null : staff.get(line.staffId()).name(),
                    discountShares.get(index),
                    amount
                )
            );
        }
        var gst = net.multiply(gstRate).movePointLeft(2).setScale(2, RoundingMode.HALF_UP);
        var total = net.add(gst);
        check(total.precision() - total.scale() <= 14, "Invoice exceeds maximum amount");
        check(request.paid().compareTo(total) <= 0, "Payment exceeds invoice total");
        return new InvoiceTotals(lines, net, gst, total);
    }

    // Round cumulative targets so each penny is allocated once.
    public static List<BigDecimal> allocateDiscount(List<BigDecimal> lineSubtotals, BigDecimal discount) {
        var total = lineSubtotals.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        check(discount.signum() >= 0 && discount.compareTo(total) <= 0, "Discount exceeds subtotal");
        var discountShares = new ArrayList<BigDecimal>();
        BigDecimal cumulativeBase = BigDecimal.ZERO,
            previousTarget = BigDecimal.ZERO;
        for (var base : lineSubtotals) {
            check(base.signum() >= 0, "Discount exceeds line value");
            cumulativeBase = cumulativeBase.add(base);
            var target =
                total.signum() == 0
                    ? BigDecimal.ZERO
                    : cumulativeBase.multiply(discount).divide(total, 2, RoundingMode.HALF_UP);
            discountShares.add(target.subtract(previousTarget));
            previousTarget = target;
        }
        return discountShares;
    }
}
