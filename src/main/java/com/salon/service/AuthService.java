package com.salon.service;

import com.salon.dto.request.LoginRequest;
import com.salon.dto.request.SalonOwnerRequest;
import com.salon.dto.response.IdResponse;
import com.salon.dto.response.LoginResponse;
import com.salon.dto.response.LogoutResponse;
import com.salon.dto.response.SalonOwnerResponse;
import com.salon.exception.BusinessException;
import com.salon.repository.AccountRepository;
import com.salon.security.Session;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

public interface AuthService {
    LoginResponse login(LoginRequest request);

    LogoutResponse logout();

    List<SalonOwnerResponse> listSalons();

    IdResponse saveSalonOwner(Long salonId, SalonOwnerRequest request);
}
