package com.salon.entity;

import com.salon.dto.request.InvoiceItemRequest;
import java.math.BigDecimal;

public record PricedInvoiceItem(
    InvoiceItemRequest line,
    CatalogItem item,
    String staffName,
    BigDecimal share,
    BigDecimal net
) {}
