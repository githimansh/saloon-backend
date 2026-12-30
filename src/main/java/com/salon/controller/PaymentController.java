package com.salon.controller;

import com.salon.dto.request.CreatePaymentRequest;
import com.salon.dto.response.InvoiceDetailResponse;
import com.salon.dto.response.PaymentResponse;
import com.salon.service.BillingService;
import com.salon.service.PaymentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/salon/payments")
@RequiredArgsConstructor
@Validated
public class PaymentController {

    private final PaymentService paymentService;
    private final BillingService billingService;

    @GetMapping
    public ResponseEntity<List<PaymentResponse>> searchPayments(
        @RequestParam(defaultValue = "") @Size(max = 300) String search,
        @RequestParam(defaultValue = "0") @Min(0) @Max(1000000) int page,
        @RequestParam(defaultValue = "50") @Min(1) @Max(500) int size
    ) {
        return ResponseEntity.ok(paymentService.searchPayments(search, page, size));
    }

    @PostMapping
    public ResponseEntity<InvoiceDetailResponse> recordPayment(
        @Valid @RequestBody CreatePaymentRequest request
    ) {
        return ResponseEntity.ok(billingService.recordPayment(request));
    }
}
