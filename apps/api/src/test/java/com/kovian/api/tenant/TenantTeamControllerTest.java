package com.kovian.api.tenant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.kovian.api.tenant.TenantAccessService.TenantMembership;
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
class TenantTeamControllerTest {
    @Mock JdbcTemplate jdbc;
    @Mock TenantAccessService tenantAccess;

    private TenantTeamController controller;
    private final UUID tenantId = UUID.fromString("00000000-0000-0000-0000-000000000411");
    private final UUID membershipId = UUID.fromString("00000000-0000-0000-0000-000000000422");

    @BeforeEach
    void setUp() {
        controller = new TenantTeamController(jdbc, tenantAccess);
    }

    @Test
    void managerCannotReadTeamDirectory() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "MANAGER", membershipId));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
            () -> controller.list(null, "atelier-demo", null, null, null, 100, 0));

        assertEquals(403, exception.getStatusCode().value());
        verifyNoInteractions(jdbc);
    }

    @Test
    void ownerCanReadOnlyMembersFromResolvedTenant() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "OWNER", membershipId));
        when(jdbc.query(any(String.class), any(org.springframework.jdbc.core.RowMapper.class), eq(tenantId), eq(100), eq(0)))
            .thenReturn(List.of());

        assertEquals(0, controller.list(null, "atelier-demo", null, null, null, 100, 0).size());
        verify(jdbc).query(any(String.class), any(org.springframework.jdbc.core.RowMapper.class), eq(tenantId), eq(100), eq(0));
    }

    @Test
    void filtersAreNormalizedAndBoundAsParameters() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "ADMIN", membershipId));
        when(jdbc.query(any(String.class), any(org.springframework.jdbc.core.RowMapper.class),
                eq(tenantId), eq("STAFF"), eq("INVITED"), eq("%Ana\\%\\_Lima%"), eq("%Ana\\%\\_Lima%"),
                eq(25), eq(50))).thenReturn(List.of());

        assertEquals(0, controller.list(null, "atelier-demo", " Ana%_Lima ", " staff ", " invited ", 25, 50).size());
        verify(jdbc).query(any(String.class), any(org.springframework.jdbc.core.RowMapper.class),
            eq(tenantId), eq("STAFF"), eq("INVITED"), eq("%Ana\\%\\_Lima%"), eq("%Ana\\%\\_Lima%"),
            eq(25), eq(50));
    }

    @Test
    void rejectsUnsupportedRoleBeforeQuerying() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "OWNER", membershipId));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
            () -> controller.list(null, "atelier-demo", null, "ROOT", null, 100, 0));

        assertEquals(400, exception.getStatusCode().value());
        verifyNoInteractions(jdbc);
    }

    @Test
    void rejectsOutOfRangePaginationBeforeQuerying() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "ADMIN", membershipId));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
            () -> controller.list(null, "atelier-demo", null, null, null, 101, 0));

        assertEquals(400, exception.getStatusCode().value());
        verifyNoInteractions(jdbc);
    }
}
