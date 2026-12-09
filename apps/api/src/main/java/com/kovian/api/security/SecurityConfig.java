package com.kovian.api.security;

import java.net.URI;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import com.kovian.api.admin.PlatformAdminAuthService;
import com.kovian.api.admin.PlatformAdminAuthenticationFilter;
import com.kovian.api.desktop.DesktopLocalAuthService;
import com.kovian.api.desktop.DesktopLocalAuthenticationFilter;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {
    @Bean
    SecurityFilterChain apiSecurityFilterChain(
            HttpSecurity http,
            @Qualifier("apiCorsConfigurationSource") CorsConfigurationSource corsConfigurationSource,
            ObjectProvider<PlatformAdminAuthService> platformAdminAuthServiceProvider,
            ObjectProvider<DesktopLocalAuthService> desktopLocalAuthServiceProvider,
            @Value("${kovian.security.issuer-uri:}") String issuerUri,
            @Value("${kovian.security.audience:kovian-api}") String expectedAudience,
            @Value("${kovian.api-docs.enabled:false}") boolean apiDocsEnabled
    ) throws Exception {
        boolean oidcConfigured = issuerUri != null && !issuerUri.isBlank()
            && expectedAudience != null && !expectedAudience.isBlank();
        DesktopLocalAuthService desktopLocalAuthService = desktopLocalAuthServiceProvider.getIfAvailable();
        boolean desktopLocalAuthEnabled = desktopLocalAuthService != null && desktopLocalAuthService.isEnabled();

        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource))
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(authorize -> {
                authorize.requestMatchers(
                    "/api/health", "/api/health/ready", "/api/public/region",
                    "/api/tenants/*/billing/webhook", "/actuator/health", "/actuator/health/**",
                    "/api/public/whatsapp/webhook", "/api/public/whatsapp/webhook/**",
                    "/api/public/assessment-forms", "/api/public/assessment-forms/**"
                ).permitAll();
                authorize.requestMatchers("/api/public/booking/**").denyAll();
                authorize.requestMatchers(HttpMethod.POST, "/api/tenants/*/saas-billing/webhook").permitAll();
                authorize.requestMatchers(HttpMethod.GET, "/api/admin/auth/status", "/api/admin/auth/bootstrap-status").permitAll();
                authorize.requestMatchers(HttpMethod.POST, "/api/admin/auth/bootstrap", "/api/admin/auth/login", "/api/admin/auth/logout").permitAll();
                authorize.requestMatchers("/api/admin/**").hasRole("PLATFORM_ADMIN");
                authorize.requestMatchers(HttpMethod.GET, "/api/updates/check", "/api/updates/tauri/**", "/api/updates/releases/**").permitAll();
                authorize.requestMatchers("/api/platform/releases", "/api/platform/releases/**").hasRole("PLATFORM_ADMIN");
                if (desktopLocalAuthEnabled) {
                    authorize.requestMatchers(
                        "/api/updates/policies", "/api/updates/installations", "/api/updates/installations/**", "/api/updates/history"
                    ).hasAuthority("DESKTOP_LOCAL_OWNER");
                } else {
                    authorize.requestMatchers(
                        "/api/updates/policies", "/api/updates/installations", "/api/updates/installations/**", "/api/updates/history"
                    ).hasRole("PLATFORM_ADMIN");
                }

                authorize.requestMatchers(HttpMethod.GET, "/api/portal/invitations/validate").permitAll();
                authorize.requestMatchers(HttpMethod.POST, "/api/portal/invitations/activate").permitAll();
                authorize.requestMatchers(HttpMethod.POST, "/api/portal/auth/login", "/api/portal/auth/logout", "/api/portal/auth/forgot-password", "/api/portal/auth/reset-password").permitAll();
                authorize.requestMatchers("/api/portal/**").permitAll();
                if (apiDocsEnabled) {
                    authorize.requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll();
                }
                if (desktopLocalAuthEnabled) {
                    authorize.requestMatchers(HttpMethod.POST, "/api/onboarding/workspaces").hasAuthority("DESKTOP_LOCAL_OWNER");
                    authorize.requestMatchers("/api/workspaces", "/api/workspaces/**").hasAuthority("DESKTOP_LOCAL_OWNER");
                    authorize.requestMatchers("/api/me", "/api/me/**").hasAuthority("DESKTOP_LOCAL_OWNER");
                    authorize.requestMatchers("/api/desktop/**").hasAuthority("DESKTOP_LOCAL_OWNER");
                    authorize.requestMatchers("/api/tenants/**").hasAuthority("DESKTOP_LOCAL_OWNER");
                }
                if (!oidcConfigured) {
                    // Fail closed until a real OIDC issuer is configured.
                    authorize.anyRequest().denyAll();
                } else {
                    authorize.anyRequest().authenticated();
                }
            });

        PlatformAdminAuthService platformAdminAuthService = platformAdminAuthServiceProvider.getIfAvailable();
        if (platformAdminAuthService != null) {
            http.addFilterBefore(
                new PlatformAdminAuthenticationFilter(platformAdminAuthService),
                UsernamePasswordAuthenticationFilter.class
            );
        }

        if (desktopLocalAuthEnabled) {
            http.addFilterBefore(
                new DesktopLocalAuthenticationFilter(desktopLocalAuthService),
                UsernamePasswordAuthenticationFilter.class
            );
        }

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

    @Bean
    CorsConfigurationSource apiCorsConfigurationSource(
            @Value("${kovian.security.cors.allowed-origins:}") String configuredOrigins
    ) {
        List<String> origins = configuredOrigins == null || configuredOrigins.isBlank()
            ? List.of()
            : Arrays.stream(configuredOrigins.split(",", -1))
                .map(String::trim)
                .filter(origin -> !origin.isEmpty())
                .distinct()
                .peek(SecurityConfig::validateOrigin)
                .toList();

        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(origins);
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of(
            HttpHeaders.AUTHORIZATION, HttpHeaders.CONTENT_TYPE, HttpHeaders.ACCEPT,
            "Idempotency-Key", "X-Request-Id", "X-Kovian-Admin-Token",
            "X-Kovian-Desktop-Token", "X-Kovian-Desktop-Client",
            "X-Kovian-Desktop-Timestamp", "X-Kovian-Desktop-Nonce"
        ));
        configuration.setExposedHeaders(List.of("X-Request-Id"));
        configuration.setAllowCredentials(false);
        configuration.setMaxAge(600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", configuration);
        source.registerCorsConfiguration("/actuator/**", configuration);
        return source;
    }

    private static void validateOrigin(String origin) {
        final URI uri;
        try {
            uri = URI.create(origin);
        } catch (IllegalArgumentException error) {
            throw new IllegalArgumentException("Invalid Kovian CORS origin: " + origin, error);
        }
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
        boolean localHttp = scheme.equals("http")
            && (host.equals("localhost") || host.equals("127.0.0.1") || host.equals("[::1]") || host.endsWith(".localhost"));
        if ((!scheme.equals("https") && !localHttp) || host.isBlank()
                || uri.getRawUserInfo() != null || uri.getRawQuery() != null
                || uri.getRawFragment() != null
                || (uri.getRawPath() != null && !uri.getRawPath().isEmpty())) {
            throw new IllegalArgumentException(
                "Kovian CORS origins must be HTTPS origins (HTTP is limited to localhost): " + origin
            );
        }
    }
}
