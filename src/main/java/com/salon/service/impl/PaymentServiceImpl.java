package com.salon.service.impl;

import com.salon.dto.request.CreatePaymentRequest;
import com.salon.dto.response.PaymentResponse;
import com.salon.exception.BusinessException;
import com.salon.repository.LedgerRepository;
import com.salon.service.PaymentService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentServiceImpl implements PaymentService {

    private final LedgerRepository ledgerRepository;

    @Transactional
    public void collectPayment(CreatePaymentRequest request) {
        BusinessException.check(ledgerRepository.applyPayment(request), "Check balance and invoice status");
        ledgerRepository.insertPayment(request);
        log.info("Payment recorded for invoice {}", request.invoiceId());
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void reversePayments(long invoiceId) {
        ledgerRepository.insertRefunds(invoiceId);
        log.info("Accounting reversal for invoice {}", invoiceId);
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> searchPayments(String search, int page, int size) {
        return ledgerRepository.searchPayments(search, page, size);
    }
}
