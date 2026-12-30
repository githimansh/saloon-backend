package com.salon.service.impl;

import com.salon.dto.request.StockAdjustmentRequest;
import com.salon.dto.response.InventoryMovementResponse;
import com.salon.dto.response.StockAdjustmentResponse;
import com.salon.enums.MovementType;
import com.salon.exception.BusinessException;
import com.salon.exception.InsufficientStockException;
import com.salon.repository.LedgerRepository;
import com.salon.service.InventoryService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class InventoryServiceImpl implements InventoryService {

    private final LedgerRepository ledgerRepository;

    @Transactional
    public void recordMovement(
        long productId,
        int quantity,
        String reason,
        MovementType type,
        Long invoiceId
    ) {
        BusinessException.check(quantity != 0, "Quantity required");
        if (!ledgerRepository.adjustStockBalance(productId, quantity, type == MovementType.CANCELLATION)) {
            throw new InsufficientStockException();
        }
        ledgerRepository.insertMovement(productId, quantity, reason, type, invoiceId);
        log.info("Inventory movement {} for product {}", type, productId);
    }

    @Transactional(readOnly = true)
    public List<InventoryMovementResponse> searchStockMovements(String search, int page, int size) {
        return ledgerRepository.searchStockMovements(search, page, size);
    }

    @Transactional
    public StockAdjustmentResponse adjustStock(StockAdjustmentRequest request) {
        recordMovement(
            request.productId(),
            request.quantity(),
            request.reason(),
            MovementType.ADJUSTMENT,
            null
        );
        return new StockAdjustmentResponse(true);
    }
}
