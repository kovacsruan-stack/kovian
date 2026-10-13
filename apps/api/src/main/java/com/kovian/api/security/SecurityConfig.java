package com.kovian.api.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.JwtDecoders;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {
    @Bean
    SecurityFilterChain apiSecurityFilterChain(
            HttpSecurity http,
            @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri:}") String issuerUri
    ) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(authorize -> {
                authorize.requestMatchers("/api/health", "/actuator/health", "/actuator/health/**").permitAll();
                if (issuerUri == null || issuerUri.isBlank()) {
                    // Fail closed until a real OIDC issuer is configured.
                    authorize.anyRequest().denyAll();
                } else {
                    authorize.anyRequest().authenticated();
                }
            });

        if (issuerUri != null && !issuerUri.isBlank()) {
            http.oauth2ResourceServer(oauth -> oauth.jwt(jwt ->
                jwt.decoder(JwtDecoders.fromIssuerLocation(issuerUri))
            ));
        }
        return http.build();
    }
}
