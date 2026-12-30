package com.salon.service;

import com.salon.dto.request.ServiceRequest;
import com.salon.dto.response.IdResponse;
import com.salon.dto.response.ServiceResponse;
import com.salon.repository.ServiceCatalogRepository;
import java.util.List;

public interface ServiceCatalogService {
    List<ServiceResponse> searchServices(String search, int page, int size);

    IdResponse createService(ServiceRequest request);

    IdResponse updateService(long serviceId, ServiceRequest request);

    IdResponse archiveService(long serviceId);
}
