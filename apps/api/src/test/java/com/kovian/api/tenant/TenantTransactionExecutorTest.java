package com.kovian.api.tenant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.UUID;
import java.util.function.Function;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.TransactionDefinition;

class TenantTransactionExecutorTest {
    private static final UUID TENANT_ID = UUID.fromString("c2c6bdb0-7f9d-4d8a-9f14-77a0a2f5c2c1");
    private static final UUID MEMBERSHIP_ID = UUID.fromString("4c52f840-6d90-4c3f-a44e-1d3f57e4e7d0");

    private final TenantAccessService accessService = mock(TenantAccessService.class);
    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final PlatformTransactionManager transactionManager = mock(PlatformTransactionManager.class);
    private TenantTransactionExecutor executor;

    @BeforeEach
    void setUp() {
        when(transactionManager.getTransaction(any(TransactionDefinition.class)))
            .thenReturn(new SimpleTransactionStatus());
        executor = new TenantTransactionExecutor(accessService, jdbc, transactionManager);
    }

    @Test
    void setsValidatedMembershipTenantLocallyBeforeExecutingWork() {
        JwtAuthenticationToken authentication = authenticatedIdentity();
        var membership = new TenantAccessService.TenantMembership(TENANT_ID, "acme", "OWNER", MEMBERSHIP_ID);
        when(accessService.resolveActiveMembership(authentication, "acme")).thenReturn(membership);
        when(jdbc.queryForObject(eq("select set_config('kovian.tenant_id', ?, true)"), eq(String.class), eq(TENANT_ID.toString())))
            .thenReturn(TENANT_ID.toString());

        String result = executor.executeForTenant(authentication, "acme", resolved -> {
            assertEquals(membership, resolved);
            return "executed";
        });

        assertEquals("executed", result);
        verify(accessService).resolveActiveMembership(authentication, "acme");
        verify(jdbc).queryForObject(eq("select set_config('kovian.tenant_id', ?, true)"), eq(String.class), eq(TENANT_ID.toString()));
    }

    @Test
    void doesNotExecuteWorkWhenMembershipResolutionFails() {
        JwtAuthenticationToken authentication = authenticatedIdentity();
        when(accessService.resolveActiveMembership(authentication, "other"))
            .thenThrow(new AccessDeniedException("No active membership"));
        @SuppressWarnings("unchecked")
        Function<TenantAccessService.TenantMembership, String> work = mock(Function.class);

        assertThrows(AccessDeniedException.class, () -> executor.executeForTenant(authentication, "other", work));

        verify(jdbc, never()).queryForObject(any(String.class), eq(String.class), any(Object.class));
        verify(work, never()).apply(any());
    }

    @Test
    void rejectsUnexpectedDatabaseContextValueBeforeExecutingWork() {
        JwtAuthenticationToken authentication = authenticatedIdentity();
        var membership = new TenantAccessService.TenantMembership(TENANT_ID, "acme", "OWNER", MEMBERSHIP_ID);
        when(accessService.resolveActiveMembership(authentication, "acme")).thenReturn(membership);
        when(jdbc.queryForObject(eq("select set_config('kovian.tenant_id', ?, true)"), eq(String.class), eq(TENANT_ID.toString())))
            .thenReturn("another-tenant");

        assertThrows(IllegalStateException.class, () -> executor.executeForTenant(authentication, "acme", ignored -> "no"));
    }
    @Test
    void rejectsIncompleteMembershipBeforeSettingContext() {
        JwtAuthenticationToken authentication = authenticatedIdentity();
        when(accessService.resolveActiveMembership(authentication, "acme"))
            .thenReturn(new TenantAccessService.TenantMembership(TENANT_ID, "acme", "OWNER", null));

        assertThrows(IllegalStateException.class, () -> executor.executeForTenant(authentication, "acme", ignored -> "no"));
        verify(jdbc, never()).queryForObject(any(String.class), eq(String.class), any(Object.class));
    }

    private static JwtAuthenticationToken authenticatedIdentity() {
        Jwt jwt = Jwt.withTokenValue("test-token")
            .header("alg", "RS256")
            .issuer("https://identity.example.test")
            .subject("user-123")
            .build();
        return new JwtAuthenticationToken(jwt, java.util.List.of(), "user-123");
    }
}