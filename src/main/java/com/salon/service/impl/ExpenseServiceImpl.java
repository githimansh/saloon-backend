package com.salon.service.impl;

import static com.salon.exception.BusinessException.found;

import com.salon.dto.request.ExpenseRequest;
import com.salon.dto.response.ExpenseResponse;
import com.salon.dto.response.IdResponse;
import com.salon.repository.ExpenseRepository;
import com.salon.service.ExpenseService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ExpenseServiceImpl implements ExpenseService {

    private final ExpenseRepository expenseRepository;

    @Transactional(readOnly = true)
    public List<ExpenseResponse> searchExpenses(String search, int page, int size) {
        return expenseRepository.searchExpenses(search, page, size);
    }

    @Transactional
    public IdResponse createExpense(ExpenseRequest request) {
        long expenseId = expenseRepository.createExpense(request);
        return new IdResponse(expenseId);
    }

    @Transactional
    public IdResponse updateExpense(long expenseId, ExpenseRequest request) {
        found(expenseRepository.updateExpense(expenseId, request));
        return new IdResponse(expenseId);
    }
}
