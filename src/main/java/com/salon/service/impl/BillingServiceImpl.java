package com.salon.service.impl;

import static com.salon.exception.BusinessException.found;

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
import com.salon.service.BillingService;
import com.salon.service.InventoryService;
import com.salon.service.InvoiceCalculationService;
import com.salon.service.PaymentService;
import java.util.HashSet;
import java.util.List;
import java.util.TreeMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class BillingServiceImpl implements BillingService {

    private final com.salon.repository.CustomerRepository customers;
    private final InvoiceRepository invoiceRepository;
    private final InvoiceCalculationService invoiceCalculationService;
    private final InventoryService inventoryService;
    private final PaymentService paymentService;

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public InvoiceDetailResponse getInvoiceById(long invoiceId) {
        return loadInvoice(invoiceId, false);
    }

    private InvoiceDetailResponse loadInvoice(long invoiceId, boolean lock) {
        var invoice = invoiceRepository.findInvoice(invoiceId, lock);
        found(invoice.isPresent());
        return new InvoiceDetailResponse(invoice.get(), invoiceRepository.findInvoiceItems(invoiceId));
    }

    @Transactional
    public InvoiceDetailResponse recordPayment(CreatePaymentRequest request) {
        paymentService.collectPayment(request);
        return getInvoiceById(request.invoiceId());
    }

    @Transactional
    public InvoiceDetailResponse createInvoice(CreateInvoiceRequest request) {
        // Serialize the salon counter and idempotency check before taking catalog locks.
        var billingSettings = invoiceRepository.lockBillingSettings();
        var previousInvoiceId = invoiceRepository.findInvoiceIdByRequest(request.requestId());
        if (previousInvoiceId.isPresent()) {
            return getInvoiceById(previousInvoiceId.get());
        }
        Long customerId = request.customerId();
        var details = request.customer();
        if (details != null && customerId == null) {
            var matches = customers.matchMobile(details.mobile());
            if (matches.size() > 1) throw new BusinessException(
                409,
                "DUPLICATE_MOBILE",
                "Multiple customers use this number"
            );
            customerId = matches.isEmpty() ? customers.createCustomer(details) : matches.getFirst();
        } else if (customerId == null || details != null) throw new BusinessException(
            400,
            "CUSTOMER_REQUIRED",
            "Provide customer details or an existing customer ID"
        );
        String customer = invoiceRepository
            .findCustomerName(customerId)
            .orElseThrow(() -> new BusinessException(400, "CUSTOMER_UNAVAILABLE", "Customer unavailable"));
        var staffIds = new HashSet<Long>();
        var serviceIds = new HashSet<Long>();
        for (var line : request.items()) {
            if (line.kind() != InvoiceItemType.SERVICE || line.staffId() == null) throw new BusinessException(
                400,
                "SERVICE_REQUIRED",
                "Choose a service and staff"
            );
            staffIds.add(line.staffId());
            serviceIds.add(line.itemId());
        }
        var totals = invoiceCalculationService.calculateTotals(
            request,
            billingSettings.gst(),
            invoiceRepository.loadCatalogItems(CatalogSource.STAFF, staffIds),
            invoiceRepository.loadCatalogItems(CatalogSource.SERVICE, serviceIds)
        );
        var number = billingSettings.prefix() + "-" + invoiceRepository.nextInvoiceSequence();
        long invoiceId = invoiceRepository.insertInvoice(request, number, customerId, customer, totals);
        invoiceRepository.insertInvoiceItems(invoiceId, totals.lines());
        if (request.paid().signum() > 0) {
            paymentService.collectPayment(
                new CreatePaymentRequest(invoiceId, request.paid(), request.method())
            );
        }
        log.info("Created invoice {}", invoiceId);
        return getInvoiceById(invoiceId);
    }

    @Transactional
    public InvoiceDetailResponse cancelInvoice(long invoiceId, CancelInvoiceRequest request) {
        var bill = loadInvoice(invoiceId, true);
        if (bill.invoice().status() != InvoiceStatus.COMPLETED) {
            throw new BusinessException(409, "ALREADY_CANCELLED", "Invoice already cancelled");
        }
        var productQuantities = new TreeMap<Long, Integer>();
        for (var item : bill.items()) {
            if (item.kind() == InvoiceItemType.PRODUCT) {
                productQuantities.merge(item.itemId(), item.quantity(), Math::addExact);
            }
        }
        productQuantities.forEach((productId, quantity) ->
            inventoryService.recordMovement(
                productId,
                quantity,
                "Void " + bill.invoice().number(),
                MovementType.CANCELLATION,
                invoiceId
            )
        );
        paymentService.reversePayments(invoiceId);
        found(
            invoiceRepository.markCancelled(
                invoiceId,
                request == null ? "Owner cancellation (no reason supplied)" : request.reason()
            )
        );
        log.info("Cancelled invoice {}", invoiceId);
        return getInvoiceById(invoiceId);
    }

    @Transactional(readOnly = true)
    public List<InvoiceResponse> searchInvoices(String search, int page, int size, boolean active) {
        return invoiceRepository.searchInvoices(search, page, size, active);
    }
}
