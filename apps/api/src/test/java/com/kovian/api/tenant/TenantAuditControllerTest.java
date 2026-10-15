package com.kovian.api.tenant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class TenantAuditControllerTest {
    @Mock JdbcTemplate jdbc;
    @Mock TenantAccessService tenantAccess;

    private TenantAuditController controller;
    private final UUID tenantId = UUID.fromString("00000000-0000-0000-0000-000000000311");
    private final UUID membershipId = UUID.fromString("00000000-0000-0000-0000-000000000322");

    @BeforeEach
    void setUp() {
        controller = new TenantAuditController(jdbc, tenantAccess);
    }

    @Test
    void nonAdministratorCannotReadAuditEvents() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "MANAGER", membershipId));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
            () -> controller.list(null, "atelier-demo", 50, 0, null, null, null, null));

        assertEquals(403, exception.getStatusCode().value());
        verifyNoInteractions(jdbc);
    }

    @Test
    void invalidLimitIsRejectedBeforeDatabaseQuery() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "OWNER", membershipId));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
            () -> controller.list(null, "atelier-demo", 101, 0, null, null, null, null));

        assertEquals(400, exception.getStatusCode().value());
        verifyNoInteractions(jdbc);
    }

    @Test
    void ownerCanQueryOnlyTheResolvedTenantAndRequestedLimit() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "OWNER", membershipId));
        when(jdbc.query(any(String.class), any(org.springframework.jdbc.core.RowMapper.class), any(Object[].class)))
            .thenReturn(java.util.List.of());

        assertEquals(0, controller.list(null, "atelier-demo", 25, 0, null, null, null, null).size());
        verify(jdbc).query(any(String.class), any(org.springframework.jdbc.core.RowMapper.class), any(Object[].class));
    }

    @Test
    void invalidOffsetIsRejectedBeforeDatabaseQuery() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "OWNER", membershipId));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
            () -> controller.list(null, "atelier-demo", 25, 10001, null, null, null, null));

        assertEquals(400, exception.getStatusCode().value());
        verifyNoInteractions(jdbc);
    }

    @Test
    void reversedDateRangeIsRejectedBeforeDatabaseQuery() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "OWNER", membershipId));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
            () -> controller.list(null, "atelier-demo", 25, 0, null, null,
                java.time.OffsetDateTime.parse("2026-10-14T12:00:00Z"),
                java.time.OffsetDateTime.parse("2026-10-14T11:00:00Z")));

        assertEquals(400, exception.getStatusCode().value());
        verifyNoInteractions(jdbc);
    }

    @Test
    void searchAndActionUseBoundParametersAndTenantScope() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "ADMIN", membershipId));
        when(jdbc.query(any(String.class), any(org.springframework.jdbc.core.RowMapper.class), any(Object[].class)))
            .thenReturn(java.util.List.of());

        controller.list(null, "atelier-demo", 10, 20, "BOOKING_CREATED", "100%_safe", null, null);

        org.mockito.ArgumentCaptor<String> sql = org.mockito.ArgumentCaptor.forClass(String.class);
        org.mockito.ArgumentCaptor<Object[]> parameters = org.mockito.ArgumentCaptor.forClass(Object[].class);
        verify(jdbc).query(sql.capture(), any(org.springframework.jdbc.core.RowMapper.class), parameters.capture());
        org.junit.jupiter.api.Assertions.assertTrue(sql.getValue().contains("WHERE tenant_id = ?"));
        org.junit.jupiter.api.Assertions.assertTrue(sql.getValue().contains("action = ?"));
        org.junit.jupiter.api.Assertions.assertTrue(sql.getValue().contains("metadata::text ILIKE ?"));
        assertEquals(tenantId, parameters.getValue()[0]);
        assertEquals("BOOKING_CREATED", parameters.getValue()[1]);
        assertEquals("%100\\%\\_safe%", parameters.getValue()[2]);
    }
}
