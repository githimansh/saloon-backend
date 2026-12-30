package com.salon.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.salon.dto.response.ErrorResponse;
import com.salon.repository.AccountRepository;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import javax.crypto.spec.SecretKeySpec;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;

@Configuration
@RequiredArgsConstructor
public class SecurityConfig {

    private final ObjectMapper objectMapper;

    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public SecretKeySpec key(@Value("${JWT_SECRET}") String secret) {
        var bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalArgumentException("JWT_SECRET needs 32 or more bytes");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    public JwtEncoder encoder(SecretKeySpec key) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(key));
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
        HttpSecurity http,
        SecretKeySpec key,
        AccountRepository accountRepository,
        @Value("${CORS_ALLOWED_ORIGINS:}") String origins
    ) throws Exception {
        var cors = new CorsConfiguration();
        cors.setAllowedOrigins(
            Arrays.stream(origins.split(","))
                .map(String::trim)
                .filter(origin -> !origin.isEmpty() && !origin.contains("*"))
                .toList()
        );
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        cors.setExposedHeaders(List.of("Content-Disposition"));
        // Only explicit Authorization headers are accepted. No cookie authentication.
        // With a same-origin reverse proxy the internal Host may differ from the browser origin.
        // Without an explicit allowlist send no cross-origin permission headers.
        if (!origins.isBlank()) {
            http.cors(configuration -> configuration.configurationSource(request -> cors));
        }
        return http
            .csrf(configuration -> configuration.disable())
            .sessionManagement(sessions -> sessions.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(authorization ->
                authorization
                    .requestMatchers("/auth/login")
                    .permitAll()
                    .requestMatchers("/admin/**")
                    .hasRole("SUPER_ADMIN")
                    .requestMatchers("/salon/**")
                    .hasRole("SALON_OWNER")
                    .anyRequest()
                    .authenticated()
            )
            .oauth2ResourceServer(resourceServer ->
                resourceServer
                    .jwt(jwtConfig ->
                        jwtConfig
                            .decoder(NimbusJwtDecoder.withSecretKey(key).build())
                            .jwtAuthenticationConverter(jwt -> {
                                if (
                                    jwt.getSubject() == null ||
                                    !jwt.getSubject().matches("[0-9]{1,18}") ||
                                    jwt.getExpiresAt() == null ||
                                    !(jwt.getClaim("ver") instanceof Number version)
                                ) {
                                    throw new BadCredentialsException("Invalid token");
                                }
                                var user = accountRepository
                                    .findById(Long.parseLong(jwt.getSubject()))
                                    .orElseThrow(() -> new BadCredentialsException("Session expired"));
                                if (user.version() != version.longValue()) {
                                    throw new BadCredentialsException("Session expired");
                                }
                                return UsernamePasswordAuthenticationToken.authenticated(
                                    user,
                                    null,
                                    List.of(new SimpleGrantedAuthority("ROLE_" + user.role()))
                                );
                            })
                    )
                    .authenticationEntryPoint((request, response, exception) -> writeError(response, 401))
                    .accessDeniedHandler((request, response, exception) -> writeError(response, 403))
            )
            .exceptionHandling(handler ->
                handler
                    .authenticationEntryPoint((request, response, exception) -> writeError(response, 401))
                    .accessDeniedHandler((request, response, exception) -> writeError(response, 403))
            )
            .build();
    }

    private void writeError(HttpServletResponse response, int code) throws IOException {
        response.setStatus(code);
        response.setContentType("application/json");
        objectMapper.writeValue(
            response.getOutputStream(),
            ErrorResponse.of(
                code == 401 ? "UNAUTHORIZED" : "FORBIDDEN",
                code == 401 ? "Sign in again" : "Access denied"
            )
        );
    }
}
