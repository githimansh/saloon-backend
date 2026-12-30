package com.salon.controller;

import com.salon.dto.request.UpdateSettingsRequest;
import com.salon.dto.response.SettingsResponse;
import com.salon.service.SalonService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/salon/settings")
@RequiredArgsConstructor
@Validated
public class SalonController {

    private final SalonService salonService;

    @GetMapping
    public ResponseEntity<SettingsResponse> getSettings() {
        return ResponseEntity.ok(salonService.getSettings());
    }

    @PutMapping
    public ResponseEntity<SettingsResponse> updateSettings(
        @Valid @RequestBody UpdateSettingsRequest request
    ) {
        return ResponseEntity.ok(salonService.updateSettings(request));
    }
}
