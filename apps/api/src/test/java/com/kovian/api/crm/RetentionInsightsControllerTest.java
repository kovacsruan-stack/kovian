package com.kovian.api.crm;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class RetentionInsightsControllerTest {
    @Mock JdbcTemplate jdbc;
    @Mock TenantAccessService tenantAccess;
    private RetentionInsightsController controller;

    @BeforeEach void setUp() { controller = new RetentionInsightsController(jdbc, tenantAccess); }

    @Test void rejectsTooShortInactiveWindowWithoutQueryingCustomerData() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(java.util.UUID.randomUUID(), "atelier-demo", "STAFF", java.util.UUID.randomUUID()));
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.getOverview(null, "atelier-demo", 7, 90, 50));
        assertEquals(400, error.getStatusCode().value());
        verifyNoInteractions(jdbc);
    }

    @Test void rejectsExcessiveCandidateLimitWithoutQueryingCustomerData() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(java.util.UUID.randomUUID(), "atelier-demo", "OWNER", java.util.UUID.randomUUID()));
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.getOverview(null, "atelier-demo", 60, 90, 1000));
        assertEquals(400, error.getStatusCode().value());
        verifyNoInteractions(jdbc);
    }
}
