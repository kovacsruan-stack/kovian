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

    @Test
    void requiresProfessionalResourceSelectionWhenActiveProfessionalsExistInTenant() {
        UUID tenantId = UUID.randomUUID();
        Jwt jwt = Jwt.withTokenValue("test-token")
            .header("alg", "RS256")
            .issuer("https://identity.example.test")
            .subject("staff-123")
            .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of()));
        when(tenantAccess.resolveActiveMembership(any(), eq("tenant")))
            .thenReturn(new TenantMembership(tenantId, "tenant", "STAFF"));
        when(jdbc.query(org.mockito.ArgumentMatchers.contains("WHERE b.tenant_id = ? AND b.idempotency_key = ?"),
            any(org.springframework.jdbc.core.RowMapper.class), eq(tenantId), eq("booking_test_key_123")))
            .thenReturn(List.of());
        when(jdbc.query(org.mockito.ArgumentMatchers.contains("SELECT duration_minutes FROM services"),
            any(org.springframework.jdbc.core.RowMapper.class), eq(tenantId), any()))
            .thenReturn(List.of(60));
        when(jdbc.query(org.mockito.ArgumentMatchers.contains("SELECT timezone_id FROM tenant_timezone_settings"),
            any(org.springframework.jdbc.core.RowMapper.class), eq(tenantId)))
            .thenReturn(List.of());
        when(jdbc.query(org.mockito.ArgumentMatchers.contains("FROM tenant_business_hours"),
            any(org.springframework.jdbc.core.RowMapper.class), eq(tenantId), any()))
            .thenReturn(List.of());
        when(jdbc.query(org.mockito.ArgumentMatchers.contains("FROM tenant_calendar_exceptions"),
            any(org.springframework.jdbc.core.RowMapper.class), eq(tenantId), any()))
            .thenReturn(List.of());
        when(jdbc.queryForObject(org.mockito.ArgumentMatchers.contains("FROM schedulable_resources"),
            eq(Integer.class), eq(tenantId)))
            .thenReturn(2);

        var ex = assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> controller.create("tenant", validRequest()));
        org.junit.jupiter.api.Assertions.assertEquals(400, ex.getStatusCode().value());
    }

    @Test
    void rejectsIdempotentReplayWhenRequestedResourceSetDiffers() {
        UUID tenantId = UUID.randomUUID();
        UUID bookingId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        UUID serviceId = UUID.randomUUID();
        UUID resourceA = UUID.randomUUID();
        UUID resourceB = UUID.randomUUID();
        Instant startsAt = Instant.now().plusSeconds(7200).truncatedTo(java.time.temporal.ChronoUnit.MICROS);
        java.time.OffsetDateTime startOdt = java.time.OffsetDateTime.ofInstant(startsAt, java.time.ZoneOffset.UTC);
        Jwt jwt = Jwt.withTokenValue("test-token")
            .header("alg", "RS256")
            .issuer("https://identity.example.test")
            .subject("staff-123")
            .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of()));
        when(tenantAccess.resolveActiveMembership(any(), eq("tenant")))
            .thenReturn(new TenantMembership(tenantId, "tenant", "STAFF"));
        var existing = new BookingController.BookingView(
            bookingId, customerId, "Customer", serviceId, "Service",
            startOdt, startOdt.plusHours(1), "CONFIRMED", "test",
            "booking_test_key_123", startOdt, startOdt
        );
        when(jdbc.query(org.mockito.ArgumentMatchers.contains("WHERE b.tenant_id = ? AND b.idempotency_key = ?"),
            any(org.springframework.jdbc.core.RowMapper.class), eq(tenantId), eq("booking_test_key_123")))
            .thenReturn(List.of(existing));
        when(jdbc.query(org.mockito.ArgumentMatchers.contains("SELECT resource_id::text FROM booking_resource_assignments"),
            any(org.springframework.jdbc.core.RowMapper.class), eq(bookingId), eq(bookingId)))
            .thenReturn(List.of(resourceA.toString()));

        var matchingReplay = controller.create("tenant", new BookingController.CreateBookingRequest(
            customerId, serviceId, startsAt, "booking_test_key_123", "test", List.of(resourceA)
        ));
        org.junit.jupiter.api.Assertions.assertEquals(bookingId, matchingReplay.id());

        var conflictingReplay = assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> controller.create("tenant", new BookingController.CreateBookingRequest(
                customerId, serviceId, startsAt, "booking_test_key_123", "test", List.of(resourceB)
            )));
        org.junit.jupiter.api.Assertions.assertEquals(409, conflictingReplay.getStatusCode().value());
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
