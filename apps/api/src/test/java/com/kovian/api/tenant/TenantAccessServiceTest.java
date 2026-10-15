package com.kovian.api.tenant;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

class TenantAccessServiceTest {
    private JdbcTemplate jdbcTemplate;
    private TenantAccessService service;

    @BeforeEach
    void setUp() {
        jdbcTemplate = org.mockito.Mockito.mock(JdbcTemplate.class);
        service = new TenantAccessService(jdbcTemplate);
    }

    @Test
    void deniesMissingAuthenticationBeforeQueryingMemberships() {
        assertThrows(AccessDeniedException.class,
            () -> service.resolveActiveMembership(null, "studio-demo"));

        verifyNoInteractions(jdbcTemplate);
    }

    @Test
    void deniesIdentityWithoutSubjectBeforeQueryingMemberships() {
        Jwt token = Jwt.withTokenValue("test-token")
            .header("alg", "none")
            .issuer("https://issuer.example")
            .build();
        JwtAuthenticationToken authentication = new JwtAuthenticationToken(token);

        assertThrows(AccessDeniedException.class,
            () -> service.resolveActiveMembership(authentication, "studio-demo"));

        verifyNoInteractions(jdbcTemplate);
    }

    @Test
    void deniesBlankTenantSlugBeforeQueryingMemberships() {
        Jwt token = Jwt.withTokenValue("test-token")
            .header("alg", "none")
            .issuer("https://issuer.example")
            .subject("user-123")
            .build();
        JwtAuthenticationToken authentication = new JwtAuthenticationToken(token);

        assertThrows(AccessDeniedException.class,
            () -> service.resolveActiveMembership(authentication, "  "));

        verifyNoInteractions(jdbcTemplate);
    }
}
