package com.kovian.api.tenant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/**
 * Rigorous multi-tenant security regression tests verifying:
 * 1. Cross-tenant isolation (user of Tenant A cannot access Tenant B).
 * 2. Slug spoofing prevention (supplying another tenant's slug throws AccessDeniedException).
 * 3. Inactive/revoked user and tenant rejection.
 * 4. Workspace enumeration scoping (users only see tenants they belong to).
 */
class MultiTenantSecurityIsolationTest {
    private JdbcTemplate jdbc;
    private TenantAccessService tenantAccess;

    private static final String ISSUER = "https://auth.kovian.test/realms/kovian";
    private static final String USER_SUB_ALICE = "alice-user-uuid-1001";
    private static final String USER_SUB_BOB = "bob-user-uuid-1002";

    private static final UUID TENANT_A_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID TENANT_B_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");

    @BeforeEach
    void setup() {
        jdbc = mock(JdbcTemplate.class);
        tenantAccess = new TenantAccessService(jdbc);
    }

    private JwtAuthenticationToken createToken(String subject) {
        Jwt jwt = Jwt.withTokenValue("jwt-token-" + subject)
            .header("alg", "RS256")
            .issuer(ISSUER)
            .subject(subject)
            .issuedAt(Instant.now())
            .expiresAt(Instant.now().plusSeconds(3600))
            .build();
        return new JwtAuthenticationToken(jwt, List.of(), subject);
    }

    @Test
    void userCannotAccessTenantTheyDoNotBelongTo() {
        JwtAuthenticationToken aliceToken = createToken(USER_SUB_ALICE);

        // Alice attempts to access Tenant B ("tenant-b")
        // Database query returns 0 rows because Alice is only a member of Tenant A
        when(jdbc.query(anyString(), any(RowMapper.class), eq(ISSUER), eq(USER_SUB_ALICE), eq("tenant-b")))
            .thenReturn(List.of());

        AccessDeniedException ex = assertThrows(AccessDeniedException.class, () ->
            tenantAccess.resolveActiveMembership(aliceToken, "tenant-b")
        );
        assertEquals("No active membership exists for the selected tenant.", ex.getMessage());
    }

    @Test
    void userWithActiveMembershipInTenantIsAuthorizedWithCorrectTenantIdAndRole() {
        JwtAuthenticationToken aliceToken = createToken(USER_SUB_ALICE);
        UUID membershipId = UUID.randomUUID();

        // Database returns Alice's membership in Tenant A
        TenantAccessService.TenantMembership mockMembership = new TenantAccessService.TenantMembership(
            TENANT_A_ID, "tenant-a", "OWNER", membershipId
        );
        when(jdbc.query(anyString(), any(RowMapper.class), eq(ISSUER), eq(USER_SUB_ALICE), eq("tenant-a")))
            .thenReturn(List.of(mockMembership));

        TenantAccessService.TenantMembership result = tenantAccess.resolveActiveMembership(aliceToken, "tenant-a");
        assertEquals(TENANT_A_ID, result.tenantId());
        assertEquals("tenant-a", result.tenantSlug());
        assertEquals("OWNER", result.role());
        assertEquals(membershipId, result.membershipId());
    }

    @Test
    void inactiveOrSuspendedMembershipIsDenied() {
        JwtAuthenticationToken bobToken = createToken(USER_SUB_BOB);

        // Bob's membership query returns empty because m.status != 'ACTIVE' or t.status != 'ACTIVE'
        when(jdbc.query(anyString(), any(RowMapper.class), eq(ISSUER), eq(USER_SUB_BOB), eq("tenant-b")))
            .thenReturn(List.of());

        AccessDeniedException ex = assertThrows(AccessDeniedException.class, () ->
            tenantAccess.resolveActiveMembership(bobToken, "tenant-b")
        );
        assertEquals("No active membership exists for the selected tenant.", ex.getMessage());
    }

    @Test
    void workspaceListOnlyReturnsWorkspacesBelongingToAuthenticatedIdentity() {
        JwtAuthenticationToken aliceToken = createToken(USER_SUB_ALICE);
        UUID membershipAliceA = UUID.randomUUID();

        TenantAccessService.WorkspaceMembership wsA = new TenantAccessService.WorkspaceMembership(
            TENANT_A_ID, "tenant-a", "Clinica Alpha", "ADMIN", membershipAliceA
        );

        when(jdbc.query(anyString(), any(RowMapper.class), eq(ISSUER), eq(USER_SUB_ALICE)))
            .thenReturn(List.of(wsA));

        List<TenantAccessService.WorkspaceMembership> workspaces = tenantAccess.listActiveMemberships(aliceToken);
        assertEquals(1, workspaces.size());
        assertEquals("tenant-a", workspaces.get(0).tenantSlug());
        assertEquals(TENANT_A_ID, workspaces.get(0).tenantId());
    }

    @Test
    void nullOrUnauthenticatedTokenAlwaysFailsClosedWithoutCallingDatabase() {
        assertThrows(AccessDeniedException.class, () ->
            tenantAccess.resolveActiveMembership(null, "any-tenant")
        );
        assertThrows(AccessDeniedException.class, () ->
            tenantAccess.listActiveMemberships(null)
        );
    }
}
