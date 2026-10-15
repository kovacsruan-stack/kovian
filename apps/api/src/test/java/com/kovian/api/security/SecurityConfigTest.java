package com.kovian.api.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

class SecurityConfigTest {
    @Test
    void corsAllowsOnlyExplicitOriginsAndDoesNotEnableCookieCredentials() {
        CorsConfigurationSource source = new SecurityConfig()
            .kovianCorsConfigurationSource("https://app.example.com, http://localhost:5173");

        HttpServletRequest request = new MockHttpServletRequest("GET", "/api/me/workspaces");
        CorsConfiguration configuration = source.getCorsConfiguration(request);

        assertEquals(List.of("https://app.example.com", "http://localhost:5173"),
            configuration.getAllowedOrigins());
        assertFalse(configuration.getAllowedOrigins().contains("*"));
        assertEquals("https://app.example.com", configuration.checkOrigin("https://app.example.com"));
        assertNull(configuration.checkOrigin("https://attacker.example"));
        assertFalse(Boolean.TRUE.equals(configuration.getAllowCredentials()));
        assertEquals(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"),
            configuration.getAllowedMethods());
    }

    @Test
    void apiAudienceValidatorAcceptsOnlyTheConfiguredResourceAudience() {
        Jwt matching = Jwt.withTokenValue("token")
            .header("alg", "RS256")
            .claim("aud", List.of("profile", "kovian-api"))
            .build();
        Jwt wrong = Jwt.withTokenValue("token")
            .header("alg", "RS256")
            .claim("aud", List.of("other-api"))
            .build();

        assertFalse(SecurityConfig.audienceValidator("kovian-api").validate(matching).hasErrors());
        assertTrue(SecurityConfig.audienceValidator("kovian-api").validate(wrong).hasErrors());
        assertTrue(SecurityConfig.audienceValidator("").validate(matching).hasErrors());
    }

    @Test
    void corsRejectsWildcardAndNonOriginEntriesAtStartup() {
        SecurityConfig config = new SecurityConfig();
        assertThrows(IllegalArgumentException.class,
            () -> config.kovianCorsConfigurationSource("*"));
        assertThrows(IllegalArgumentException.class,
            () -> config.kovianCorsConfigurationSource("https://app.example.com/path"));
        assertThrows(IllegalArgumentException.class,
            () -> config.kovianCorsConfigurationSource("https://user:password@app.example.com"));
        assertThrows(IllegalArgumentException.class,
            () -> config.kovianCorsConfigurationSource("null"));
    }
}
