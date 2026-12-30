package com.salon.service.impl;

import static com.salon.exception.BusinessException.check;
import static com.salon.exception.BusinessException.found;

import com.salon.dto.request.LoginRequest;
import com.salon.dto.request.SalonOwnerRequest;
import com.salon.dto.response.IdResponse;
import com.salon.dto.response.LoginResponse;
import com.salon.dto.response.LogoutResponse;
import com.salon.dto.response.SalonOwnerResponse;
import com.salon.exception.BusinessException;
import com.salon.repository.AccountRepository;
import com.salon.security.Session;
import com.salon.service.AuthService;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthServiceImpl implements AuthService, CommandLineRunner {

    private final AccountRepository accountRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final String dummyPasswordHash = new BCryptPasswordEncoder(12).encode(
        UUID.randomUUID().toString()
    );

    private String encodePassword(String password) {
        check(
            password != null &&
                !password.isBlank() &&
                password.length() >= 10 &&
                password.getBytes(StandardCharsets.UTF_8).length <= 72,
            "Use 10–72 bytes for password"
        );
        return passwordEncoder.encode(password);
    }

    @Override
    public void run(String... args) {
        var mobile = System.getenv("ADMIN_MOBILE");
        if (mobile != null && !mobile.isBlank() && !accountRepository.hasAdmin()) {
            check(mobile.matches("[0-9]{10}"), "Invalid admin mobile");
            accountRepository.insertAccount(null, mobile, encodePassword(System.getenv("ADMIN_PASSWORD")));
        }
    }

    public LoginResponse login(LoginRequest request) {
        var credentials = accountRepository.findByMobile(request.mobile()).orElse(null);
        if (
            request.password().getBytes(StandardCharsets.UTF_8).length > 72 ||
            !passwordEncoder.matches(
                request.password(),
                credentials == null ? dummyPasswordHash : credentials.hash()
            ) ||
            credentials == null
        ) {
            log.warn("Login rejected");
            throw new BusinessException(401, "UNAUTHORIZED", "Invalid credentials or disabled account");
        }
        var principal = credentials.principal();
        var now = Instant.now();
        var claims = JwtClaimsSet.builder()
            .issuedAt(now)
            .expiresAt(now.plusSeconds(28800))
            .subject(Long.toString(principal.id()))
            .claim("ver", principal.version())
            .build();
        return new LoginResponse(
            principal.role(),
            jwtEncoder
                .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue()
        );
    }

    public LogoutResponse logout() {
        return new LogoutResponse(accountRepository.revokeSessions(Session.account().id()));
    }

    @Transactional(readOnly = true)
    public List<SalonOwnerResponse> listSalons() {
        return accountRepository.listSalons();
    }

    @Transactional
    public IdResponse saveSalonOwner(Long salonId, SalonOwnerRequest request) {
        boolean keepPassword =
            salonId != null && (request.password() == null || request.password().isEmpty());
        String encoded = keepPassword ? null : encodePassword(request.password());
        if (salonId == null) {
            salonId = accountRepository.createSalon(request);
            accountRepository.insertAccount(salonId, request.mobile(), encoded);
        } else {
            found(accountRepository.updateSalonOwner(salonId, request, encoded));
        }
        return new IdResponse(salonId);
    }
}
