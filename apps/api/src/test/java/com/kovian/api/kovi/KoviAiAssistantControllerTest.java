package com.kovian.api.kovi;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.kovian.api.tenant.TenantAccessService;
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
class KoviAiAssistantControllerTest {

    @Mock
    private GeminiService geminiService;

    @Mock
    private TenantAccessService tenantAccess;

    @Mock
    private JdbcTemplate jdbc;

    private KoviAiAssistantController controller;

    private final UUID tenantId = UUID.fromString("00000000-0000-0000-0000-000000000801");
    private final UUID memberId = UUID.fromString("00000000-0000-0000-0000-000000000802");

    @BeforeEach
    void setUp() {
        controller = new KoviAiAssistantController(geminiService, tenantAccess, jdbc);
    }

    @Test
    void viewerRoleIsRejectedWith403() {
        when(tenantAccess.resolveActiveMembership(any(), eq("demo-tenant")))
                .thenReturn(new TenantMembership(tenantId, "demo-tenant", "VIEWER", memberId));

        var request = new KoviAiAssistantController.ExtractCustomerRequest("Cadastre Mariana");

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.extractCustomer(null, "demo-tenant", request));

        assertEquals(403, error.getStatusCode().value());
        verifyNoInteractions(geminiService);
    }

    @Test
    void statusReportsGeminiConfiguration() {
        when(tenantAccess.resolveActiveMembership(any(), eq("demo-tenant")))
                .thenReturn(new TenantMembership(tenantId, "demo-tenant", "STAFF", memberId));
        when(geminiService.isConfigured()).thenReturn(true);
        when(geminiService.getModel()).thenReturn("gemini-3.8-flash");

        var status = controller.status(null, "demo-tenant");

        assertTrue(status.configured());
        assertEquals("gemini-3.8-flash", status.model());
        assertTrue(status.providerDescription().contains("gemini-3.8-flash"));
    }

    @Test
    void statusReportsUnconfiguredWhenKeyIsMissingOrDisabled() {
        when(tenantAccess.resolveActiveMembership(any(), eq("demo-tenant")))
                .thenReturn(new TenantMembership(tenantId, "demo-tenant", "STAFF", memberId));
        when(geminiService.isConfigured()).thenReturn(false);
        when(geminiService.getModel()).thenReturn("gemini-3.8-flash");

        var status = controller.status(null, "demo-tenant");

        assertFalse(status.configured());
        assertEquals("gemini-3.8-flash", status.model());
    }

    @Test
    void extractCustomerCallsGeminiAndAudits() {
        when(tenantAccess.resolveActiveMembership(any(), eq("demo-tenant")))
                .thenReturn(new TenantMembership(tenantId, "demo-tenant", "STAFF", memberId));

        var draft = new GeminiExtractionResult.CustomerDraft("Mariana Rios", "mariana@exemplo.com", "11987654321", null);
        when(geminiService.extractCustomerIntent("Cadastre Mariana Rios"))
                .thenReturn(GeminiExtractionResult.success(draft, "{}"));

        var request = new KoviAiAssistantController.ExtractCustomerRequest("Cadastre Mariana Rios");
        var response = controller.extractCustomer(null, "demo-tenant", request);

        assertEquals("SUCCESS", response.status());
        assertNotNull(response.customerDraft());
        assertEquals("Mariana Rios", response.customerDraft().fullName());
        verify(jdbc, times(1)).update(anyString(), eq(tenantId), eq(memberId), anyString(), anyString());
    }

    @Test
    void extractCustomerEnforcesQuotaWhenEntitlementsProvided() {
        var entitlements = mock(com.kovian.api.billing.SaasPlanEntitlements.class);
        var customController = new KoviAiAssistantController(geminiService, tenantAccess, jdbc, entitlements);

        when(tenantAccess.resolveActiveMembership(any(), eq("demo-tenant")))
                .thenReturn(new TenantMembership(tenantId, "demo-tenant", "STAFF", memberId));
        doThrow(new ResponseStatusException(org.springframework.http.HttpStatus.TOO_MANY_REQUESTS, "Quota exceeded"))
                .when(entitlements).requireAiAllowanceAvailable(tenantId);

        var request = new KoviAiAssistantController.ExtractCustomerRequest("Cadastre Mariana Rios");
        var ex = assertThrows(ResponseStatusException.class,
                () -> customController.extractCustomer(null, "demo-tenant", request));

        assertEquals(429, ex.getStatusCode().value());
        verifyNoInteractions(geminiService);
    }

    @Test
    void extractCustomerRejectsPlanWithoutAiEntitlement() {
        var entitlements = mock(com.kovian.api.billing.SaasPlanEntitlements.class);
        var customController = new KoviAiAssistantController(geminiService, tenantAccess, jdbc, entitlements);

        when(tenantAccess.resolveActiveMembership(any(), eq("demo-tenant")))
                .thenReturn(new TenantMembership(tenantId, "demo-tenant", "STAFF", memberId));
        doThrow(new ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN, "Plan does not include AI"))
                .when(entitlements).requireAiAllowanceAvailable(tenantId);

        var request = new KoviAiAssistantController.ExtractCustomerRequest("Cadastre Mariana Rios");
        var ex = assertThrows(ResponseStatusException.class,
                () -> customController.extractCustomer(null, "demo-tenant", request));

        assertEquals(403, ex.getStatusCode().value());
        verifyNoInteractions(geminiService);
    }
}
