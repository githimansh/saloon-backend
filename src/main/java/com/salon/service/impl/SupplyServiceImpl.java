package com.salon.service.impl;

import static com.salon.exception.BusinessException.found;

import com.salon.dto.request.SupplyRequest;
import com.salon.dto.response.IdResponse;
import com.salon.dto.response.SupplyResponse;
import com.salon.entity.Supply;
import com.salon.repository.SupplyRepository;
import com.salon.service.SupplyService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SupplyServiceImpl implements SupplyService {

    private final SupplyRepository supplyRepository;

    @Override
    @Transactional(readOnly = true)
    public List<SupplyResponse> searchSupplies(String search, int page, int size) {
        return supplyRepository.searchSupplies(search, page, size).stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional
    public IdResponse createSupply(SupplyRequest request) {
        long supplyId = supplyRepository.createSupply(request);
        return new IdResponse(supplyId);
    }

    @Override
    @Transactional
    public IdResponse updateSupply(long supplyId, SupplyRequest request) {
        found(supplyRepository.updateSupply(supplyId, request));
        return new IdResponse(supplyId);
    }

    @Override
    @Transactional
    public IdResponse archiveSupply(long supplyId) {
        found(supplyRepository.archiveSupply(supplyId));
        return new IdResponse(supplyId);
    }

    private SupplyResponse toResponse(Supply product) {
        return new SupplyResponse(
            product.id(),
            product.salonId(),
            product.name(),
            product.price(),
            product.stock(),
            product.threshold(),
            product.archived()
        );
    }
}
