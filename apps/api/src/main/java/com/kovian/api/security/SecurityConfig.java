package com.kovian.api.security;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Arrays;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class SecurityConfig {
    private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

    @Bean
    CorsConfigurationSource kovianCorsConfigurationSource(
            @Value("${kovian.web.allowed-origins:http://localhost:5173,http://localhost:4173}") String configuredOrigins) {
        List<String> origins = Arrays.stream(configuredOrigins.split(","))
            .map(String::trim)
            .filter(origin -> !origin.isBlank())
            .distinct()
            .peek(SecurityConfig::validateBrowserOrigin)
            .toList();
        log.info("Configured browser CORS origins: {}", origins);

        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(origins);
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept", "X-Request-Id"));
        configuration.setExposedHeaders(List.of("X-Request-Id"));
        configuration.setAllowCredentials(false);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", configuration);
        return source;
    }

    private static void validateBrowserOrigin(String origin) {
        if ("*".equals(origin) || "null".equalsIgnoreCase(origin)) {
            throw new IllegalArgumentException("Wildcard and opaque browser origins are not allowed: " + origin);
        }
        try {
            URI uri = new URI(origin);
            String scheme = uri.getScheme();
            if (scheme == null
                    || !("https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme))
                    || uri.getHost() == null
                    || uri.getRawUserInfo() != null
                    || uri.getRawQuery() != null
                    || uri.getRawFragment() != null
                    || (uri.getRawPath() != null && !uri.getRawPath().isEmpty())) {
                throw new IllegalArgumentException("CORS entries must be exact HTTP(S) origins without paths: " + origin);
            }
        } catch (URISyntaxException exception) {
            throw new IllegalArgumentException("Invalid CORS browser origin: " + origin, exception);
        }
    }

    @Bean
    SecurityFilterChain apiSecurityFilterChain(
            HttpSecurity http,
            @Value("${kovian.security.issuer-uri:}") String issuerUri,
            @Value("${kovian.security.audience:}") String audience
    ) throws Exception {
        http
            .cors(Customizer.withDefaults())
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(authorize -> {
                authorize.requestMatchers("/api/health", "/api/health/ready", "/actuator/health", "/actuator/health/**").permitAll();
                authorize.requestMatchers(HttpMethod.GET, "/api/public/booking/**").permitAll();
                authorize.requestMatchers(HttpMethod.POST, "/api/public/booking/**").permitAll();
                // Mercado Pago has no user session; every webhook is authenticated by its HMAC signature.
                authorize.requestMatchers(HttpMethod.POST, "/api/tenants/*/saas-billing/webhook").permitAll();
                if (issuerUri == null || issuerUri.isBlank() || audience == null || audience.isBlank()) {
                    // Fail closed until both issuer and API audience are configured.
                    authorize.anyRequest().denyAll();
                } else {
                    authorize.anyRequest().authenticated();
                }
            });

        if (issuerUri != null && !issuerUri.isBlank() && audience != null && !audience.isBlank()) {
            NimbusJwtDecoder decoder = NimbusJwtDecoder.withIssuerLocation(issuerUri).build();
            decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(issuerUri), audienceValidator(audience)
            ));
            http.oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.decoder(decoder)));
        }
        return http.build();
    }

    static OAuth2TokenValidator<Jwt> audienceValidator(String expectedAudience) {
        String expected = expectedAudience == null ? "" : expectedAudience.trim();
        return token -> !expected.isBlank() && token.getAudience().contains(expected)
            ? OAuth2TokenValidatorResult.success()
            : OAuth2TokenValidatorResult.failure(new OAuth2Error(
                "invalid_token", "Required API audience is missing", null));
    }
}
