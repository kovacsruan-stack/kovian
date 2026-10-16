package com.kovian.api.tenant;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;

class TenantAccessServiceTest {
    private final JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
    private final TenantAccessService tenantAccessService = new TenantAccessService(jdbcTemplate);

    @Test
    void rejectsMissingAuthenticationBeforeQueryingTheDatabase() {
        assertThrows(
            AccessDeniedException.class,
            () -> tenantAccessService.resolveActiveMembership(null, "acme")
        );
        verifyNoInteractions(jdbcTemplate);
    }

    @Test
    void rejectsBlankTenantSlugBeforeQueryingTheDatabase() {
        var jwt = org.springframework.security.oauth2.jwt.Jwt.withTokenValue("test-token")
            .header("alg", "RS256")
            .issuer("https://identity.example.test")
            .subject("user-123")
            .build();
        var authentication = new org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken(
            jwt, java.util.List.of(), "user-123"
        );

        assertThrows(
            AccessDeniedException.class,
            () -> tenantAccessService.resolveActiveMembership(authentication, " ")
        );
        verifyNoInteractions(jdbcTemplate);
    }
}
