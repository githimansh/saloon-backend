package com.salon.controller;

import com.salon.dto.request.ServiceRequest;
import com.salon.dto.response.IdResponse;
import com.salon.dto.response.ServiceResponse;
import com.salon.service.ServiceCatalogService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/salon/services")
@RequiredArgsConstructor
@Validated
public class ServiceController {

    private final ServiceCatalogService serviceCatalogService;

    @GetMapping
    public ResponseEntity<List<ServiceResponse>> searchServices(
        @RequestParam(defaultValue = "") @Size(max = 300) String search,
        @RequestParam(defaultValue = "0") @Min(0) @Max(1000000) int page,
        @RequestParam(defaultValue = "50") @Min(1) @Max(500) int size
    ) {
        return ResponseEntity.ok(serviceCatalogService.searchServices(search, page, size));
    }

    @PostMapping
    public ResponseEntity<IdResponse> createService(@Valid @RequestBody ServiceRequest request) {
        return ResponseEntity.ok(serviceCatalogService.createService(request));
    }

    @PutMapping("/{serviceId}")
    public ResponseEntity<IdResponse> updateService(
        @PathVariable @Positive long serviceId,
        @Valid @RequestBody ServiceRequest request
    ) {
        return ResponseEntity.ok(serviceCatalogService.updateService(serviceId, request));
    }

    @DeleteMapping("/{serviceId}")
    public ResponseEntity<IdResponse> archiveService(@PathVariable @Positive long serviceId) {
        return ResponseEntity.ok(serviceCatalogService.archiveService(serviceId));
    }
}
