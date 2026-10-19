package com.kovian.api.scheduling;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class SchedulableResourceControllerTest {
    @Mock JdbcTemplate jdbc;
    @Mock TenantAccessService tenantAccess;
    private SchedulableResourceController controller;
    private final UUID tenantId = UUID.fromString("00000000-0000-0000-0000-000000000611");
    private final UUID membershipId = UUID.fromString("00000000-0000-0000-0000-000000000622");

    @BeforeEach void setUp() { controller = new SchedulableResourceController(jdbc, tenantAccess); }

    @Test void viewerCannotCreateResourcesOrTouchDatabase() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "VIEWER", membershipId));
        ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> controller.create(null,
            "atelier-demo", new SchedulableResourceController.CreateResourceRequest("Sala 1", "ROOM", null)));
        assertEquals(403, error.getStatusCode().value());
        verifyNoInteractions(jdbc);
    }

    @Test void unsupportedResourceTypeIsRejectedBeforeDatabaseAccess() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "STAFF", membershipId));
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.list(null, "atelier-demo", "UNKNOWN", false));
        assertEquals(400, error.getStatusCode().value());
        verifyNoInteractions(jdbc);
    }

    @Test void availabilityWindowCannotExceedThirtyOneDays() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "STAFF", membershipId));
        OffsetDateTime from = OffsetDateTime.parse("2026-01-01T00:00:00Z");
        OffsetDateTime to = from.plusDays(32);
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.availability(null, "atelier-demo", from, to, null));
        assertEquals(400, error.getStatusCode().value());
        verifyNoInteractions(jdbc);
    }

    @Test void invalidIntervalIsRejected() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "STAFF", membershipId));
        OffsetDateTime from = OffsetDateTime.parse("2026-01-02T00:00:00Z");
        OffsetDateTime to = from.minusHours(1);
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.availability(null, "atelier-demo", from, to, null));
        assertEquals(400, error.getStatusCode().value());
        verifyNoInteractions(jdbc);
    }

    @Test void staffCannotClearBookingResourceAssignments() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "VIEWER", membershipId));
        UUID bookingId = UUID.fromString("00000000-0000-0000-0000-000000000633");
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.clearAssignments(null, "atelier-demo", bookingId));
        assertEquals(403, error.getStatusCode().value());
        verifyNoInteractions(jdbc);
    }

    @Test void clearAssignmentsRequiresAnActiveBookingInTheSameTenant() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "ADMIN", membershipId));
        UUID bookingId = UUID.fromString("00000000-0000-0000-0000-000000000644");
        when(jdbc.query(anyString(), any(org.springframework.jdbc.core.RowMapper.class), any(), any()))
            .thenReturn(java.util.List.of());
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.clearAssignments(null, "atelier-demo", bookingId));
        assertEquals(404, error.getStatusCode().value());
        verify(jdbc, never()).update(startsWith("DELETE FROM booking_resource_assignments"), any(), any());
    }

    @Test void managerRoleRequiredToIncludeInactiveResources() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "STAFF", membershipId));
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.list(null, "atelier-demo", null, true));
        assertEquals(403, error.getStatusCode().value());
        verifyNoInteractions(jdbc);
    }
}
