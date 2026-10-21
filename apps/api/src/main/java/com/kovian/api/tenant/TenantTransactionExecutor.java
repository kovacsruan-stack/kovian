package com.kovian.api.tenant;

import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Runs tenant-scoped database work in one Spring-managed transaction and sets
 * the PostgreSQL tenant context transaction-locally on that same connection.
 * The tenant UUID is obtained from the authenticated identity's active membership,
 * never from a request-supplied UUID.
 */
@Service
public class TenantTransactionExecutor {
    private static final String SET_TENANT_CONTEXT_SQL =
        "select set_config('kovian.tenant_id', ?, true)";

    private final TenantAccessService tenantAccessService;
    private final JdbcTemplate jdbcTemplate;
    private final TransactionTemplate transactionTemplate;

    public TenantTransactionExecutor(
            TenantAccessService tenantAccessService,
            JdbcTemplate jdbcTemplate,
            PlatformTransactionManager transactionManager) {
        this.tenantAccessService = Objects.requireNonNull(tenantAccessService, "tenantAccessService");
        this.jdbcTemplate = Objects.requireNonNull(jdbcTemplate, "jdbcTemplate");
        this.transactionTemplate = new TransactionTemplate(
            Objects.requireNonNull(transactionManager, "transactionManager"));
    }

    /**
     * Resolves membership and executes the callback atomically. The transaction
     * is rolled back by Spring if membership validation, context setup, or work fails.
     */
    public <T> T executeForTenant(
            JwtAuthenticationToken authentication,
            String tenantSlug,
            Function<TenantAccessService.TenantMembership, T> work) {
        Objects.requireNonNull(work, "work");
        return transactionTemplate.execute(status -> {
            TenantAccessService.TenantMembership membership =
                tenantAccessService.resolveActiveMembership(authentication, tenantSlug);
            UUID tenantId = membership.tenantId();
            if (tenantId == null || membership.membershipId() == null) {
                throw new IllegalStateException("Active tenant membership is incomplete.");
            }

            // true means transaction-local; PostgreSQL resets it at transaction end,
            // including rollback, preventing tenant context leaking through pooled connections.
            String configuredTenant = jdbcTemplate.queryForObject(
                SET_TENANT_CONTEXT_SQL, String.class, tenantId.toString());
            if (!tenantId.toString().equals(configuredTenant)) {
                throw new IllegalStateException("PostgreSQL tenant context did not match the validated membership.");
            }
            return work.apply(membership);
        });
    }
}