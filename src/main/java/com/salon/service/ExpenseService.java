package com.salon.service;

import com.salon.dto.request.ExpenseRequest;
import com.salon.dto.response.ExpenseResponse;
import com.salon.dto.response.IdResponse;
import com.salon.repository.ExpenseRepository;
import java.util.List;

public interface ExpenseService {
    List<ExpenseResponse> searchExpenses(String search, int page, int size);

    IdResponse createExpense(ExpenseRequest request);

    IdResponse updateExpense(long expenseId, ExpenseRequest request);
}
