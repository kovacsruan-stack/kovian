package com.kovian.api.membership;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.web.server.ResponseStatusException;

class MembershipControllerTest {
    private JdbcTemplate jdbc;
    private TenantAccessService tenantAccess;
    private MembershipController controller;
    private UUID tenantId;
    private UUID membershipId;
    private UUID contractId;

    @BeforeEach
    void setUp() {
        jdbc = org.mockito.Mockito.mock(JdbcTemplate.class);
        tenantAccess = org.mockito.Mockito.mock(TenantAccessService.class);
        controller = new MembershipController(jdbc, tenantAccess);
        tenantId = UUID.randomUUID();
        membershipId = UUID.randomUUID();
        contractId = UUID.randomUUID();
        when(tenantAccess.resolveActiveMembership(null, "studio-demo"))
            .thenReturn(new TenantMembership(tenantId, "studio-demo", "MANAGER", membershipId));
    }

    @Test
    void terminalContractCannotBeReactivated() {
        when(jdbc.update(anyString(), eq("ACTIVE"), eq(tenantId), eq(contractId))).thenReturn(0);
        when(jdbc.query(anyString(), org.mockito.ArgumentMatchers.<RowMapper<String>>any(),
            eq(tenantId), eq(contractId))).thenReturn(List.of("CANCELLED"));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.updateStatus(null, "studio-demo", contractId,
                new MembershipController.UpdateMembershipStatusRequest("ACTIVE")));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(jdbc).update(org.mockito.ArgumentMatchers.argThat(sql ->
            sql.contains("status NOT IN ('CANCELLED', 'EXPIRED')")),
            eq("ACTIVE"), eq(tenantId), eq(contractId));
    }

    @Test
    void statusUpdateReturnsNotFoundWhenContractIsOutsideTenantOrMissing() {
        when(jdbc.update(anyString(), eq("ACTIVE"), eq(tenantId), eq(contractId))).thenReturn(0);
        when(jdbc.query(anyString(), org.mockito.ArgumentMatchers.<RowMapper<String>>any(),
            eq(tenantId), eq(contractId))).thenReturn(List.of());

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.updateStatus(null, "studio-demo", contractId,
                new MembershipController.UpdateMembershipStatusRequest("ACTIVE")));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    }
}
