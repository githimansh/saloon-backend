package com.salon.service.impl;

import static com.salon.exception.BusinessException.found;

import com.salon.dto.request.ServiceRequest;
import com.salon.dto.response.IdResponse;
import com.salon.dto.response.ServiceResponse;
import com.salon.exception.BusinessException;
import com.salon.repository.ServiceCatalogRepository;
import com.salon.service.ServiceCatalogService;
import java.util.HashSet;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ServiceCatalogServiceImpl implements ServiceCatalogService {

    private final ServiceCatalogRepository serviceCatalogRepository;

    @Transactional(readOnly = true)
    public List<ServiceResponse> searchServices(String search, int page, int size) {
        return serviceCatalogRepository.searchServices(search, page, size);
    }

    @Transactional
    public IdResponse createService(ServiceRequest request) {
        serviceCatalogRepository.lockCatalog();
        long serviceId = serviceCatalogRepository.createService(request);
        saveComponents(serviceId, request);
        return new IdResponse(serviceId);
    }

    @Transactional
    public IdResponse updateService(long serviceId, ServiceRequest request) {
        serviceCatalogRepository.lockCatalog();
        found(serviceCatalogRepository.updateService(serviceId, request));
        saveComponents(serviceId, request);
        return new IdResponse(serviceId);
    }

    @Transactional
    public IdResponse archiveService(long serviceId) {
        serviceCatalogRepository.lockCatalog();
        checkStandalone(serviceId);
        serviceCatalogRepository.clearComponents(serviceId);
        found(serviceCatalogRepository.archiveService(serviceId));
        return new IdResponse(serviceId);
    }

    private void checkStandalone(long id) {
        if (serviceCatalogRepository.inCombo(id)) throw new BusinessException(
            409,
            "IN_COMBO",
            "Remove this service from its combo first"
        );
    }

    private void saveComponents(long id, ServiceRequest request) {
        var ids = request.componentIds();
        serviceCatalogRepository.clearComponents(id);
        if (ids == null || ids.isEmpty()) return;
        checkStandalone(id);
        if (
            ids.size() < 2 || new HashSet<>(ids).size() != ids.size() || ids.contains(id)
        ) throw new BusinessException(400, "INVALID_COMBO", "Choose at least two distinct services");
        for (long member : ids)
            if (!serviceCatalogRepository.addComponent(id, member)) throw new BusinessException(
                400,
                "INVALID_MEMBER",
                "Choose active individual services only"
            );
    }
}
