package com.kovian.api.trainer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.when;

import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

@ExtendWith(MockitoExtension.class)
class TrainerModuleControllerTest {
    @Mock private TenantAccessService tenantAccess;
    @Spy private MfitCapabilityCatalog capabilityCatalog = new MfitCapabilityCatalog();
    @Mock private JwtAuthenticationToken authentication;
    @InjectMocks private TrainerModuleController controller;

    @Test
    void returnsInformationalOverviewOnlyForResolvedWorkspaceMembership() {
        when(tenantAccess.resolveActiveMembership(authentication, "studio-rk"))
            .thenReturn(new TenantMembership(UUID.randomUUID(), "studio-rk", "OWNER", UUID.randomUUID()));

        var result = controller.overview(authentication, "studio-rk");

        assertEquals("trainer-ruan", result.moduleKey());
        assertEquals("studio-rk", result.workspaceSlug());
        assertEquals("DOCUMENTED_IMPLEMENTED_RUNTIME_UNVERIFIED", result.fitnessFederation().status());
        assertEquals("fitness.get_student_context", result.fitnessFederation().tool());
        assertEquals("READ_ONLY", result.fitnessFederation().accessMode());
        assertEquals("NOT_CONNECTED", result.koviAi().connectionStatus());
        assertEquals("DRAFT_PR", result.koviAi().agentCatalogStatus());
        assertEquals(9, result.koviAi().agentCount());
        assertEquals("https://github.com/kovacsruan-stack/kovi-ai/pull/49", result.koviAi().reviewUrl());
        assertEquals("NOT_CONNECTED", result.mfit().connectionStatus());
        assertEquals("PENDING_SERVER_AUTHORIZATION_AND_SCHEMA_VALIDATION", result.mfit().adapterStatus());
        assertEquals("DRAFT_PR", result.koviAi().agentCatalogStatus());
        assertEquals(9, result.koviAi().agentCount());
        assertFalse(result.capabilities().isEmpty());
    }
}
