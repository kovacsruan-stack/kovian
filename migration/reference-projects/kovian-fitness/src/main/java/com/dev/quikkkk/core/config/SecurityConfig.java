package com.dev.quikkkk.core.config;

import com.dev.quikkkk.core.security.JwtFilter;
import com.dev.quikkkk.core.security.LocalDevAuthenticationFilter;
import com.dev.quikkkk.core.security.PlatformSubscriptionAccessFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Arrays;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {
    private static final String[] PUBLIC_URLS = {
            "/api/v1/internal/kovi/**", "/api/v1/auth/signup", "/api/v1/auth/signin",
            "/api/v1/account-action/verify-email", "/api/v1/account-action/resend-verification",
            "/api/v1/account-action/forgot-password", "/api/v1/account-action/reset-password",
            "/api/v1/telegram/webhook", "/api/v1/payment-gateway/webhooks/**", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html",
            "/swagger-resources/**", "/webjars/**", "/actuator/health", "/actuator/health/**", "/actuator/prometheus"
    };

    private final JwtFilter filter;
    private final LocalDevAuthenticationFilter localDevAuthenticationFilter;
    private final PlatformSubscriptionAccessFilter platformSubscriptionAccessFilter;
    private final ObjectMapper objectMapper;
    private final String allowedOrigins;

    public SecurityConfig(
            JwtFilter filter,
            LocalDevAuthenticationFilter localDevAuthenticationFilter,
            @org.springframework.context.annotation.Lazy PlatformSubscriptionAccessFilter platformSubscriptionAccessFilter,
            ObjectMapper objectMapper,
            @Value("${app.cors.allowed-origins:}") String allowedOrigins) {
        this.filter = filter;
        this.localDevAuthenticationFilter = localDevAuthenticationFilter;
        this.platformSubscriptionAccessFilter = platformSubscriptionAccessFilter;
        this.objectMapper = objectMapper;
        this.allowedOrigins = allowedOrigins;
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(origin -> !origin.isBlank())
                .forEach(config::addAllowedOrigin);
        config.setAllowedMethods(java.util.List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(java.util.List.of("Authorization", "Content-Type", "Idempotency-Key", "X-Request-ID", "X-Business-Unit-Id", "X-KOVIAN-LOCAL-AUTH"));
        config.setExposedHeaders(java.util.List.of("X-Request-ID", "Retry-After"));
        config.setAllowCredentials(false);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) {
        return http.cors(Customizer.withDefaults()).csrf(AbstractHttpConfigurer::disable)
                .exceptionHandling(ex -> ex.authenticationEntryPoint((request, response, authException) -> {
                    response.setStatus(HttpStatus.UNAUTHORIZED.value());
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    objectMapper.writeValue(response.getWriter(), Map.of(
                            "status", 401,
                            "error", "UNAUTHORIZED",
                            "message", "Authentication required",
                            "timestamp", LocalDateTime.now().toString()
                    ));
                }).accessDeniedHandler((request, response, accessDeniedException) -> {
                    response.setStatus(HttpStatus.FORBIDDEN.value());
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    objectMapper.writeValue(response.getWriter(), Map.of(
                            "status", 403,
                            "error", "FORBIDDEN",
                            "message", "You don't have permission to access this resource",
                            "timestamp", LocalDateTime.now().toString()
                    ));
                }))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(PUBLIC_URLS).permitAll()
                        .anyRequest().authenticated())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .headers(headers -> headers
                        .httpStrictTransportSecurity(hsts -> hsts.maxAgeInSeconds(31536000).includeSubDomains(true))
                        .frameOptions(HeadersConfigurer.FrameOptionsConfig::deny)
                        .contentTypeOptions(content -> {})
                        .addHeaderWriter((request, response) -> response.setHeader("Cross-Origin-Resource-Policy", "same-origin"))
                        .addHeaderWriter((request, response) -> response.setHeader("Permissions-Policy", "camera=(), microphone=(), geolocation=()"))
                        .referrerPolicy(referrer -> referrer.policy(
                                ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN)))
                .addFilterBefore(localDevAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(filter, UsernamePasswordAuthenticationFilter.class)
                .addFilterAfter(platformSubscriptionAccessFilter, JwtFilter.class)
                .build();
    }
}
