package com.kovian.api.tenant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class TenantBusinessProfileControllerTest {
    @Mock JdbcTemplate jdbc;
    @Mock TenantAccessService tenantAccess;
    private TenantBusinessProfileController controller;
    private final UUID tenantId = UUID.fromString("00000000-0000-0000-0000-000000000111");
    private final UUID membershipId = UUID.fromString("00000000-0000-0000-0000-000000000222");

    @BeforeEach
    void setUp() {
        controller = new TenantBusinessProfileController(jdbc, tenantAccess);
    }

    @Test
    void ownerCanSaveProfileAndSchedulingTimezoneTogether() {
        when(tenantAccess.resolveActiveMembership(any(), eq("workspace")))
            .thenReturn(new TenantMembership(tenantId, "workspace", "OWNER", membershipId));
        var result = controller.update(null, "workspace",
            new TenantBusinessProfileController.UpdateBusinessProfileRequest(
                "fitness", "31999990000", "https://example.test", "America/Sao_Paulo"));
        assertEquals("FITNESS", result.businessType());
        assertEquals("America/Sao_Paulo", result.timezone());
        verify(jdbc).update(anyString(), eq(tenantId), eq("FITNESS"), eq("31999990000"),
            eq("https://example.test"), eq("America/Sao_Paulo"));
        verify(jdbc).update(anyString(), eq(tenantId), eq("America/Sao_Paulo"));
        verify(jdbc).update(anyString(), eq(tenantId), eq(membershipId), eq(tenantId),
            eq("{\"businessType\":\"FITNESS\",\"timezone\":\"America/Sao_Paulo\"}"));
    }

    @Test
    void staffCannotUpdateBusinessProfile() {
        when(tenantAccess.resolveActiveMembership(any(), eq("workspace")))
            .thenReturn(new TenantMembership(tenantId, "workspace", "STAFF", membershipId));
        try {
            controller.update(null, "workspace",
                new TenantBusinessProfileController.UpdateBusinessProfileRequest(
                    "GENERAL", null, null, "UTC"));
            fail("Staff must not update business profile");
        } catch (ResponseStatusException exception) {
            assertEquals(403, exception.getStatusCode().value());
        }
        verify(jdbc, never()).update(anyString(), any(Object[].class));
    }
}
