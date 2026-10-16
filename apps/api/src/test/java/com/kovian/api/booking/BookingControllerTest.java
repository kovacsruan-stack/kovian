package com.kovian.api.booking;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

class BookingControllerTest {
    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final TenantAccessService tenantAccess = mock(TenantAccessService.class);
    private final BookingController controller = new BookingController(jdbc, tenantAccess);

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void unauthenticatedBookingCreationFailsBeforeTenantOrDatabaseAccess() {
        assertThrows(AccessDeniedException.class, () -> controller.create("tenant", validRequest()));

        verifyNoInteractions(tenantAccess, jdbc);
    }

    @Test
    void viewerCannotCreateBookingsOrTouchTheDatabase() {
        Jwt jwt = Jwt.withTokenValue("test-token")
            .header("alg", "RS256")
            .issuer("https://identity.example.test")
            .subject("viewer-123")
            .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of()));
        when(tenantAccess.resolveActiveMembership(any(), eq("tenant")))
            .thenReturn(new TenantMembership(UUID.randomUUID(), "tenant", "VIEWER"));

        assertThrows(AccessDeniedException.class, () -> controller.create("tenant", validRequest()));

        verifyNoInteractions(jdbc);
    }

    private static BookingController.CreateBookingRequest validRequest() {
        return new BookingController.CreateBookingRequest(
            UUID.randomUUID(),
            UUID.randomUUID(),
            Instant.now().plusSeconds(3600),
            "booking_test_key_123",
            "test"
        );
    }
}
