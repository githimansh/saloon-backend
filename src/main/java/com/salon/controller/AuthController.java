package com.salon.controller;

import com.salon.dto.request.LoginRequest;
import com.salon.dto.request.SalonOwnerRequest;
import com.salon.dto.response.IdResponse;
import com.salon.dto.response.LoginResponse;
import com.salon.dto.response.LogoutResponse;
import com.salon.dto.response.SalonOwnerResponse;
import com.salon.service.AuthService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/auth/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/auth/logout")
    public ResponseEntity<LogoutResponse> logout() {
        return ResponseEntity.ok(authService.logout());
    }

    @GetMapping("/admin/salons")
    public ResponseEntity<List<SalonOwnerResponse>> listSalons() {
        return ResponseEntity.ok(authService.listSalons());
    }

    @PostMapping("/admin/salons")
    public ResponseEntity<IdResponse> createSalonOwner(@Valid @RequestBody SalonOwnerRequest request) {
        return ResponseEntity.ok(authService.saveSalonOwner(null, request));
    }

    @PutMapping("/admin/salons/{salonId}")
    public ResponseEntity<IdResponse> updateSalonOwner(
        @PathVariable @Positive Long salonId,
        @Valid @RequestBody SalonOwnerRequest request
    ) {
        return ResponseEntity.ok(authService.saveSalonOwner(salonId, request));
    }
}
