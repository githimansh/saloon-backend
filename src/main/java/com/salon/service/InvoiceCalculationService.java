package com.salon.service;

import com.salon.dto.request.CreateInvoiceRequest;
import com.salon.entity.CatalogItem;
import com.salon.entity.InvoiceTotals;
import com.salon.entity.PricedInvoiceItem;
import com.salon.enums.InvoiceItemType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public interface InvoiceCalculationService {
    InvoiceTotals calculateTotals(
        CreateInvoiceRequest request,
        BigDecimal gstRate,
        Map<Long, CatalogItem> staff,
        Map<Long, CatalogItem> services
    );

    static List<BigDecimal> allocateDiscount(List<BigDecimal> lineSubtotals, BigDecimal discount) {
        return com.salon.service.impl.InvoiceCalculationServiceImpl.allocateDiscount(lineSubtotals, discount);
    }
}
