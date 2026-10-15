package com.kovian.api.kovi;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class KoviToolControllerTest {
    @Mock JdbcTemplate jdbc;
    @Mock TenantAccessService tenantAccess;
    private KoviToolController controller;
    private final UUID tenantId = UUID.fromString("00000000-0000-0000-0000-000000000711");
    private final UUID requester = UUID.fromString("00000000-0000-0000-0000-000000000712");
    private final UUID approver = UUID.fromString("00000000-0000-0000-0000-000000000713");
    private final UUID runId = UUID.fromString("00000000-0000-0000-0000-000000000714");

    @BeforeEach void setUp() { controller = new KoviToolController(jdbc, tenantAccess, new ObjectMapper()); }

    @Test void catalogOnlyExposesExplicitlyGovernedToolForResolvedWorkspace() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "STAFF", requester));
        var tools = controller.tools(null, "atelier-demo");
        assertEquals(1, tools.size());
        assertEquals("customer.create", tools.get(0).key());
        assertEquals("MEDIUM", tools.get(0).risk());
        assertEquals("WRITE", tools.get(0).effect());
        verifyNoInteractions(jdbc);
    }

    @Test void viewerCannotRequestMutationAndDatabaseRemainsUntouched() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "VIEWER", requester));
        var request = new KoviToolController.CreateCustomerToolRequest("idem-1",
            new KoviToolController.CreateCustomerArguments("Ana Lima", null, null, null));
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.requestCustomerCreate(null, "atelier-demo", request));
        assertEquals(403, error.getStatusCode().value());
        verifyNoInteractions(jdbc);
    }

    @Test void blankIdempotencyKeyIsRejectedBeforeDatabaseAccess() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "STAFF", requester));
        var request = new KoviToolController.CreateCustomerToolRequest("   ",
            new KoviToolController.CreateCustomerArguments("Ana Lima", null, null, null));
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.requestCustomerCreate(null, "atelier-demo", request));
        assertEquals(400, error.getStatusCode().value());
        verifyNoInteractions(jdbc);
    }

    @Test void oversizedIdempotencyKeyIsRejectedBeforeDatabaseAccess() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "STAFF", requester));
        var request = new KoviToolController.CreateCustomerToolRequest("k".repeat(121),
            new KoviToolController.CreateCustomerArguments("Ana Lima", null, null, null));
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.requestCustomerCreate(null, "atelier-demo", request));
        assertEquals(400, error.getStatusCode().value());
        verifyNoInteractions(jdbc);
    }

    @Test void requesterCannotApproveTheirOwnPendingOperation() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "OWNER", requester));
        @SuppressWarnings({"rawtypes", "unchecked"})
        List<KoviToolController.PendingRun> pending = List.of(new KoviToolController.PendingRun(runId, requester, "customer.create", "{}"));
        when(jdbc.query(anyString(), any(RowMapper.class), any(Object[].class)))
            .thenReturn((List) pending);
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.approve(null, "atelier-demo", runId));
        assertEquals(403, error.getStatusCode().value());
        verify(jdbc, times(1)).query(anyString(), any(RowMapper.class), any(Object[].class));
        verify(jdbc, never()).update(anyString(), any(Object[].class));
    }

    @Test void nonAdministratorCannotApproveAnotherMembersOperation() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "MANAGER", approver));
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.approve(null, "atelier-demo", runId));
        assertEquals(403, error.getStatusCode().value());
        verifyNoInteractions(jdbc);
    }

}
