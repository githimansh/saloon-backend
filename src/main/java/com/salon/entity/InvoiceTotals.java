package com.salon.entity;

import java.math.BigDecimal;
import java.util.List;

public record InvoiceTotals(
    List<PricedInvoiceItem> lines,
    BigDecimal net,
    BigDecimal gst,
    BigDecimal total
) {}
