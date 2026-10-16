package com.kovian.api.security;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {
    @Bean
    SecurityFilterChain apiSecurityFilterChain(
            HttpSecurity http,
            @Value("${kovian.security.issuer-uri:}") String issuerUri,
            @Value("${kovian.security.audience:kovian-api}") String expectedAudience
    ) throws Exception {
        boolean oidcConfigured = issuerUri != null && !issuerUri.isBlank()
            && expectedAudience != null && !expectedAudience.isBlank();

        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(authorize -> {
                authorize.requestMatchers("/api/health", "/api/health/ready", "/api/public/region", "/api/tenants/*/billing/webhook", "/actuator/health", "/actuator/health/**").permitAll();
                if (!oidcConfigured) {
                    // Fail closed until a real OIDC issuer is configured.
                    authorize.anyRequest().denyAll();
                } else {
                    authorize.anyRequest().authenticated();
                }
            });

        if (oidcConfigured) {
            NimbusJwtDecoder decoder = NimbusJwtDecoder.withIssuerLocation(issuerUri).build();
            OAuth2TokenValidator<Jwt> issuerAndTime = JwtValidators.createDefaultWithIssuer(issuerUri);
            OAuth2TokenValidator<Jwt> audience = new JwtClaimValidator<List<String>>(
                "aud", values -> values != null && values.contains(expectedAudience)
            );
            decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(issuerAndTime, audience));
            http.oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.decoder(decoder)));
        }
        return http.build();
    }
}
