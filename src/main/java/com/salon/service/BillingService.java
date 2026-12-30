package com.salon.service;

import com.salon.dto.request.CancelInvoiceRequest;
import com.salon.dto.request.CreateInvoiceRequest;
import com.salon.dto.request.CreatePaymentRequest;
import com.salon.dto.response.InvoiceDetailResponse;
import com.salon.dto.response.InvoiceResponse;
import com.salon.enums.InvoiceItemType;
import com.salon.enums.InvoiceStatus;
import com.salon.enums.MovementType;
import com.salon.exception.BusinessException;
import com.salon.repository.InvoiceRepository;
import com.salon.repository.InvoiceRepository.CatalogSource;
import java.util.HashSet;
import java.util.List;
import java.util.TreeMap;

public interface BillingService {
    InvoiceDetailResponse getInvoiceById(long invoiceId);

    InvoiceDetailResponse recordPayment(CreatePaymentRequest request);

    InvoiceDetailResponse createInvoice(CreateInvoiceRequest request);

    InvoiceDetailResponse cancelInvoice(long invoiceId, CancelInvoiceRequest request);

    List<InvoiceResponse> searchInvoices(String search, int page, int size, boolean active);
}
