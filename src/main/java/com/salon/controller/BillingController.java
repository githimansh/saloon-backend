package com.salon.controller;

import com.salon.dto.request.CancelInvoiceRequest;
import com.salon.dto.request.CreateInvoiceRequest;
import com.salon.dto.response.InvoiceDetailResponse;
import com.salon.dto.response.InvoiceResponse;
import com.salon.service.BillingService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/salon/invoices")
@RequiredArgsConstructor
@Validated
public class BillingController {

    private final BillingService billingService;

    @GetMapping
    public ResponseEntity<List<InvoiceResponse>> searchInvoices(
        @RequestParam(defaultValue = "") @Size(max = 300) String search,
        @RequestParam(defaultValue = "0") @Min(0) @Max(1000000) int page,
        @RequestParam(defaultValue = "50") @Min(1) @Max(500) int size,
        @RequestParam(defaultValue = "false") boolean active
    ) {
        return ResponseEntity.ok(billingService.searchInvoices(search, page, size, active));
    }

    @PostMapping
    public ResponseEntity<InvoiceDetailResponse> createInvoice(
        @Valid @RequestBody CreateInvoiceRequest request
    ) {
        return ResponseEntity.ok(billingService.createInvoice(request));
    }

    @GetMapping("/{invoiceId}")
    public ResponseEntity<InvoiceDetailResponse> getInvoiceById(@PathVariable @Positive long invoiceId) {
        return ResponseEntity.ok(billingService.getInvoiceById(invoiceId));
    }

    @PatchMapping("/{invoiceId}/cancel")
    public ResponseEntity<InvoiceDetailResponse> cancelInvoice(
        @PathVariable @Positive long invoiceId,
        @Valid @RequestBody(required = false) CancelInvoiceRequest request
    ) {
        return ResponseEntity.ok(billingService.cancelInvoice(invoiceId, request));
    }
}
