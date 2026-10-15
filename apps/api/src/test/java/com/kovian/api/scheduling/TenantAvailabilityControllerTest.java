package com.kovian.api.scheduling;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class TenantAvailabilityControllerTest {
    @Mock JdbcTemplate jdbc;
    @Mock TenantAccessService tenantAccess;
    private TenantAvailabilityController controller;
    private final UUID tenantId = UUID.fromString("00000000-0000-0000-0000-000000000711");
    private final UUID membershipId = UUID.fromString("00000000-0000-0000-0000-000000000722");

    @BeforeEach void setUp() { controller = new TenantAvailabilityController(jdbc, tenantAccess); }

    @Test void staffCannotChangeBusinessHours() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "STAFF", membershipId));
        var request = new TenantAvailabilityController.ReplaceBusinessHoursRequest(List.of(
            new TenantAvailabilityController.BusinessHoursInput(1, true,
                LocalTime.of(9, 0), LocalTime.of(17, 0), 30, 10)));
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.replaceHours(null, "atelier-demo", request));
        assertEquals(403, error.getStatusCode().value());
        verifyNoInteractions(jdbc);
    }

    @Test void duplicateWeekdaysAreRejectedBeforeWrites() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "ADMIN", membershipId));
        var day = new TenantAvailabilityController.BusinessHoursInput(1, true,
            LocalTime.of(9, 0), LocalTime.of(17, 0), 30, 0);
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.replaceHours(null, "atelier-demo",
                new TenantAvailabilityController.ReplaceBusinessHoursRequest(List.of(day, day))));
        assertEquals(400, error.getStatusCode().value());
        verifyNoInteractions(jdbc);
    }

    @Test void invalidOpenIntervalIsRejectedBeforeWrites() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "OWNER", membershipId));
        var invalid = new TenantAvailabilityController.BusinessHoursInput(2, true,
            LocalTime.of(17, 0), LocalTime.of(9, 0), 30, 0);
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.replaceHours(null, "atelier-demo",
                new TenantAvailabilityController.ReplaceBusinessHoursRequest(List.of(invalid))));
        assertEquals(400, error.getStatusCode().value());
        verifyNoInteractions(jdbc);
    }

    @Test void closedDayCannotCarryTimes() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "MANAGER", membershipId));
        var invalid = new TenantAvailabilityController.BusinessHoursInput(7, false,
            LocalTime.of(9, 0), null, 30, 0);
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.replaceHours(null, "atelier-demo",
                new TenantAvailabilityController.ReplaceBusinessHoursRequest(List.of(invalid))));
        assertEquals(400, error.getStatusCode().value());
        verifyNoInteractions(jdbc);
    }

    @Test void closedExceptionCannotIncludeOpeningTimes() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "OWNER", membershipId));
        var invalid = new TenantAvailabilityController.CalendarExceptionInput(
            LocalDate.of(2026, 12, 25), true, LocalTime.of(9, 0), null, "Natal");
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.upsertException(null, "atelier-demo", invalid));
        assertEquals(400, error.getStatusCode().value());
        verifyNoInteractions(jdbc);
    }

    @Test void staffCannotChangeTenantTimezone() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "STAFF", membershipId));
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.setTimezone(null, "atelier-demo",
                new TenantAvailabilityController.TenantTimezoneInput("America/Sao_Paulo")));
        assertEquals(403, error.getStatusCode().value());
        verifyNoInteractions(jdbc);
    }

    @Test void invalidIanaTimezoneIsRejectedBeforeWrite() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "OWNER", membershipId));
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.setTimezone(null, "atelier-demo",
                new TenantAvailabilityController.TenantTimezoneInput("Mars/Olympus")));
        assertEquals(400, error.getStatusCode().value());
        verifyNoInteractions(jdbc);
    }
}
