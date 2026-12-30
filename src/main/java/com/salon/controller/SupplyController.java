package com.salon.controller;

import com.salon.dto.request.SupplyRequest;
import com.salon.dto.response.IdResponse;
import com.salon.dto.response.SupplyResponse;
import com.salon.service.SupplyService;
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
@RequestMapping("/salon/inventory/supplies")
@RequiredArgsConstructor
@Validated
public class SupplyController {

    private final SupplyService supplyService;

    @GetMapping
    public ResponseEntity<List<SupplyResponse>> searchSupplies(
        @RequestParam(defaultValue = "") @Size(max = 300) String search,
        @RequestParam(defaultValue = "0") @Min(0) @Max(1000000) int page,
        @RequestParam(defaultValue = "50") @Min(1) @Max(500) int size
    ) {
        return ResponseEntity.ok(supplyService.searchSupplies(search, page, size));
    }

    @PostMapping
    public ResponseEntity<IdResponse> createSupply(@Valid @RequestBody SupplyRequest request) {
        return ResponseEntity.ok(supplyService.createSupply(request));
    }

    @PutMapping("/{supplyId}")
    public ResponseEntity<IdResponse> updateSupply(
        @PathVariable @Positive long supplyId,
        @Valid @RequestBody SupplyRequest request
    ) {
        return ResponseEntity.ok(supplyService.updateSupply(supplyId, request));
    }

    @DeleteMapping("/{supplyId}")
    public ResponseEntity<IdResponse> archiveSupply(@PathVariable @Positive long supplyId) {
        return ResponseEntity.ok(supplyService.archiveSupply(supplyId));
    }
}
