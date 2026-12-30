package com.salon.service;

import com.salon.dto.request.StockAdjustmentRequest;
import com.salon.dto.response.InventoryMovementResponse;
import com.salon.dto.response.StockAdjustmentResponse;
import com.salon.enums.MovementType;
import com.salon.exception.BusinessException;
import com.salon.exception.InsufficientStockException;
import com.salon.repository.LedgerRepository;
import java.util.List;

public interface InventoryService {
    void recordMovement(long productId, int quantity, String reason, MovementType type, Long invoiceId);

    List<InventoryMovementResponse> searchStockMovements(String search, int page, int size);

    StockAdjustmentResponse adjustStock(StockAdjustmentRequest request);
}
