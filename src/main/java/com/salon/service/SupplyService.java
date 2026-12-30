package com.salon.service;

import com.salon.dto.request.SupplyRequest;
import com.salon.dto.response.IdResponse;
import com.salon.dto.response.SupplyResponse;
import java.util.List;

public interface SupplyService {
    List<SupplyResponse> searchSupplies(String search, int page, int size);

    IdResponse createSupply(SupplyRequest request);

    IdResponse updateSupply(long supplyId, SupplyRequest request);

    IdResponse archiveSupply(long supplyId);
}
