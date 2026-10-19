package com.kovian.api.tenant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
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

@ExtendWith(MockitoExtension.class)
class TenantOnboardingPreferencesControllerTest {
    @Mock JdbcTemplate jdbc;
    @Mock TenantAccessService tenantAccess;
    private TenantOnboardingPreferencesController controller;
    private final UUID tenantId = UUID.fromString("00000000-0000-0000-0000-000000000111");
    private final UUID membershipId = UUID.fromString("00000000-0000-0000-0000-000000000222");

    @BeforeEach
    void setUp() {
        controller = new TenantOnboardingPreferencesController(jdbc, tenantAccess);
        when(tenantAccess.resolveActiveMembership(any(), eq("workspace")))
            .thenReturn(new TenantMembership(tenantId, "workspace", "STAFF", membershipId));
    }

    @Test
    void firstVisitAutomaticallyOpensTheGuidedTutorial() {
        when(jdbc.query(anyString(), any(org.springframework.jdbc.core.RowMapper.class), eq(membershipId)))
            .thenReturn(java.util.List.of());
        var result = controller.get(null, "workspace");
        assertEquals(false, result.dismissed());
        assertEquals(true, result.guideOpen());
        assertEquals(0, result.guideStep());
        assertEquals(false, result.initialized());
    }

    @Test
    void savesPreferencesAgainstTheAuthorizedMembershipNotTheTenantOrClientIdentity() {
        var result = controller.update(null, "workspace",
            new TenantOnboardingPreferencesController.UpdateOnboardingPreferences(true, true, 2));
        assertEquals(true, result.dismissed());
        assertEquals(true, result.guideOpen());
        assertEquals(2, result.guideStep());
        assertEquals(true, result.initialized());
        verify(jdbc).update(anyString(), eq(membershipId), eq(true), eq(true), eq(2));
    }

    @Test
    void preferencesCanBeSavedByAnActiveStaffMembership() {
        var result = controller.update(null, "workspace",
            new TenantOnboardingPreferencesController.UpdateOnboardingPreferences(false, false, 0));
        assertEquals(false, result.dismissed());
        assertEquals(false, result.guideOpen());
        assertEquals(0, result.guideStep());
        assertEquals(true, result.initialized());
        verify(jdbc).update(anyString(), eq(membershipId), eq(false), eq(false), eq(0));
    }
}
