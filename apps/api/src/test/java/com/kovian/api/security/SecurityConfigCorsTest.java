package com.kovian.api.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

class SecurityConfigCorsTest {
    private final SecurityConfig securityConfig = new SecurityConfig();

    @Test
    void registersExactOriginsWithoutCookiesAndAllowsBearerPreflightHeaders() {
        CorsConfigurationSource source =
            securityConfig.apiCorsConfigurationSource("https://app.example.com, http://localhost:3000");
        CorsConfiguration configuration = source.getCorsConfiguration(
            new MockHttpServletRequest("OPTIONS", "/api/tenants/acme/bookings")
        );

        assertEquals(
            java.util.List.of("https://app.example.com", "http://localhost:3000"),
            configuration.getAllowedOrigins()
        );
        assertFalse(configuration.getAllowCredentials());
        assertEquals(
            java.util.List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"),
            configuration.getAllowedMethods()
        );
        org.junit.jupiter.api.Assertions.assertTrue(configuration.getAllowedHeaders().contains("Authorization"));
    }

    @Test
    void rejectsWildcardsInsecureRemoteOriginsAndOriginPaths() {
        assertThrows(IllegalArgumentException.class, () -> securityConfig.apiCorsConfigurationSource("*"));
        assertThrows(IllegalArgumentException.class, () -> securityConfig.apiCorsConfigurationSource("http://app.example.com"));
        assertThrows(IllegalArgumentException.class, () -> securityConfig.apiCorsConfigurationSource("https://app.example.com/path"));
        assertThrows(IllegalArgumentException.class, () -> securityConfig.apiCorsConfigurationSource("https://user@app.example.com"));
        assertThrows(IllegalArgumentException.class, () -> securityConfig.apiCorsConfigurationSource("https://app.example.com?next=other"));
        assertThrows(IllegalArgumentException.class, () -> securityConfig.apiCorsConfigurationSource("https://app.example.com#fragment"));
    }

    @Test
    void acceptsTheTauriWindowsWebviewOriginAsAnExactLocalOrigin() {
        CorsConfigurationSource source =
            securityConfig.apiCorsConfigurationSource("http://tauri.localhost");
        CorsConfiguration configuration = source.getCorsConfiguration(
            new MockHttpServletRequest("OPTIONS", "/api/desktop/runtime/status")
        );

        assertEquals(java.util.List.of("http://tauri.localhost"), configuration.getAllowedOrigins());
        assertFalse(configuration.getAllowCredentials());
    }
}
