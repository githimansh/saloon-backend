package com.salon.service;

import com.salon.dto.request.CreatePaymentRequest;
import com.salon.dto.response.PaymentResponse;
import com.salon.exception.BusinessException;
import com.salon.repository.LedgerRepository;
import java.util.List;

public interface PaymentService {
    void collectPayment(CreatePaymentRequest request);

    void reversePayments(long invoiceId);

    List<PaymentResponse> searchPayments(String search, int page, int size);
}
