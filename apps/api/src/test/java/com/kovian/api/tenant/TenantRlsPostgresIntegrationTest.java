package com.kovian.api.tenant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.transaction.support.TransactionTemplate;
import com.zaxxer.hikari.HikariDataSource;

/** Real PostgreSQL regression coverage for transaction-local tenant RLS context. */
class TenantRlsPostgresIntegrationTest {
    private static final String RUNTIME_ROLE = "kovian_rls_test_runtime";
    private static final String ISSUER = "https://kovian-rls.integration.test";

    private static HikariDataSource dataSource;
    private static JdbcTemplate jdbc;
    private static TransactionTemplate transactions;
    private static TenantTransactionExecutor tenantTransactions;

    @BeforeAll
    static void initializeDatabase() {
        String url = System.getenv("KOVIAN_TEST_DATABASE_URL");
        String username = System.getenv("KOVIAN_TEST_DATABASE_USERNAME");
        String password = System.getenv("KOVIAN_TEST_DATABASE_PASSWORD");
        boolean configured = url != null && !url.isBlank()
            && username != null && !username.isBlank() && password != null;
        String message = "KOVIAN_TEST_DATABASE_URL, KOVIAN_TEST_DATABASE_USERNAME and KOVIAN_TEST_DATABASE_PASSWORD are required.";
        if ("true".equalsIgnoreCase(System.getenv("CI"))) {
            org.junit.jupiter.api.Assertions.assertTrue(configured, message);
        } else {
            Assumptions.assumeTrue(configured, message);
        }

        DriverManagerDataSource migrationDataSource = new DriverManagerDataSource(url, username, password);
        Flyway.configure().dataSource(migrationDataSource).locations("classpath:db/migration").load().migrate();

        dataSource = new HikariDataSource();
        dataSource.setJdbcUrl(url);
        dataSource.setUsername(username);
        dataSource.setPassword(password);
        dataSource.setMaximumPoolSize(1);
        dataSource.setMinimumIdle(1);
        dataSource.setConnectionTimeout(5000);
        dataSource.setPoolName("kovian-rls-integration");

        jdbc = new JdbcTemplate(dataSource);
        jdbc.execute("""
            DO $role$
            BEGIN
                IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'kovian_rls_test_runtime') THEN
                    CREATE ROLE kovian_rls_test_runtime NOLOGIN NOBYPASSRLS;
                END IF;
            END
            $role$
            """);
        jdbc.execute("GRANT USAGE ON SCHEMA public TO " + RUNTIME_ROLE);
        jdbc.execute("GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO " + RUNTIME_ROLE);
        jdbc.execute("GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO " + RUNTIME_ROLE);

        transactions = new TransactionTemplate(new org.springframework.jdbc.datasource.DataSourceTransactionManager(dataSource));
        TenantAccessService accessService = new TenantAccessService(jdbc);
        tenantTransactions = new TenantTransactionExecutor(accessService, jdbc,
            new org.springframework.jdbc.datasource.DataSourceTransactionManager(dataSource));
    }

    @AfterAll
    static void closePool() {
        if (dataSource != null) {
            dataSource.close();
        }
    }

    @Test
    void rlsDeniesMissingAndCrossTenantContextAndTransactionLocalContextDoesNotLeakAcrossPooledReuse() {
        TenantFixture tenantA = createTenant("a");
        TenantFixture tenantB = createTenant("b");
        UUID customerA = createCustomer(tenantA.tenantId(), "A customer");
        UUID customerB = createCustomer(tenantB.tenantId(), "B customer");
        jdbc.update("INSERT INTO tenant_membership_onboarding_preferences (membership_id) VALUES (?)", tenantA.membershipId());
        jdbc.update("INSERT INTO tenant_membership_onboarding_preferences (membership_id) VALUES (?)", tenantB.membershipId());

        Integer visibleWithoutContext = transactions.execute(status -> {
            jdbc.execute("SET LOCAL ROLE " + RUNTIME_ROLE);
            return jdbc.queryForObject("SELECT count(*) FROM customers WHERE id IN (?, ?)",
                Integer.class, customerA, customerB);
        });
        assertEquals(0, visibleWithoutContext);

        Integer visibleToTenantA = tenantTransactions.executeForTenant(tenantA.authentication(), tenantA.slug(), membership -> {
            jdbc.execute("SET LOCAL ROLE " + RUNTIME_ROLE);
            assertEquals(tenantA.tenantId(), membership.tenantId());
            return jdbc.queryForObject("SELECT count(*) FROM customers WHERE id IN (?, ?)",
                Integer.class, customerA, customerB);
        });
        assertEquals(1, visibleToTenantA);

        Integer visiblePreferencesToTenantA = tenantTransactions.executeForTenant(
            tenantA.authentication(), tenantA.slug(), membership -> {
                jdbc.execute("SET LOCAL ROLE " + RUNTIME_ROLE);
                return jdbc.queryForObject("SELECT count(*) FROM tenant_membership_onboarding_preferences WHERE membership_id IN (?, ?)",
                    Integer.class, tenantA.membershipId(), tenantB.membershipId());
            });
        assertEquals(1, visiblePreferencesToTenantA);

        assertThrows(DataAccessException.class, () -> tenantTransactions.executeForTenant(
            tenantA.authentication(), tenantA.slug(), membership -> {
                jdbc.execute("SET LOCAL ROLE " + RUNTIME_ROLE);
                jdbc.update("INSERT INTO tenant_membership_onboarding_preferences (membership_id) VALUES (?)",
                    tenantB.membershipId());
                return null;
            }));

        Integer crossTenantRead = tenantTransactions.executeForTenant(tenantA.authentication(), tenantA.slug(), membership -> {
            jdbc.execute("SET LOCAL ROLE " + RUNTIME_ROLE);
            return jdbc.queryForObject("SELECT count(*) FROM customers WHERE tenant_id = ?",
                Integer.class, tenantB.tenantId());
        });
        assertEquals(0, crossTenantRead);

        assertThrows(DataAccessException.class, () -> tenantTransactions.executeForTenant(
            tenantA.authentication(), tenantA.slug(), membership -> {
                jdbc.execute("SET LOCAL ROLE " + RUNTIME_ROLE);
                jdbc.update("INSERT INTO customers (tenant_id, full_name) VALUES (?, ?)",
                    tenantB.tenantId(), "cross-tenant write must fail");
                return null;
            }));

        assertThrows(DataAccessException.class, () -> transactions.execute(status -> {
            jdbc.execute("SET LOCAL ROLE " + RUNTIME_ROLE);
            jdbc.queryForObject("SELECT set_config('kovian.tenant_id', ?, true)", String.class, "not-a-uuid");
            return jdbc.queryForObject("SELECT count(*) FROM customers", Integer.class);
        }));

        // The pool is deliberately size one: this checks the same physical connection
        // after a committed tenant transaction has returned it to the pool.
        Integer visibleAfterTenantTransaction = transactions.execute(status -> {
            jdbc.execute("SET LOCAL ROLE " + RUNTIME_ROLE);
            return jdbc.queryForObject("SELECT count(*) FROM customers WHERE id IN (?, ?)",
                Integer.class, customerA, customerB);
        });
        assertEquals(0, visibleAfterTenantTransaction);
    }

    private static TenantFixture createTenant(String suffix) {
        UUID tenantId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        String slug = "rls-" + suffix + "-" + UUID.randomUUID().toString().substring(0, 8);
        String subject = "subject-" + UUID.randomUUID();
        jdbc.update("INSERT INTO tenants (id, slug, display_name, status) VALUES (?, ?, ?, 'ACTIVE')",
            tenantId, slug, "RLS " + suffix);
        jdbc.update("""
            INSERT INTO users (id, email, display_name, status, identity_issuer, external_subject)
            VALUES (?, ?, ?, 'ACTIVE', ?, ?)
            """, userId, userId + "@integration.test", "RLS User " + suffix, ISSUER, subject);
        UUID membershipId = UUID.randomUUID();
        jdbc.update("""
            INSERT INTO tenant_memberships (id, tenant_id, user_id, role, status)
            VALUES (?, ?, ?, 'OWNER', 'ACTIVE')
            """, membershipId, tenantId, userId);
        Jwt jwt = Jwt.withTokenValue("integration-token")
            .header("alg", "RS256")
            .issuer(ISSUER)
            .subject(subject)
            .build();
        return new TenantFixture(tenantId, slug, membershipId,
            new JwtAuthenticationToken(jwt, java.util.List.of(), subject));
    }

    private static UUID createCustomer(UUID tenantId, String name) {
        UUID customerId = UUID.randomUUID();
        jdbc.update("INSERT INTO customers (id, tenant_id, full_name) VALUES (?, ?, ?)", customerId, tenantId, name);
        return customerId;
    }

    private record TenantFixture(UUID tenantId, String slug, UUID membershipId,
            JwtAuthenticationToken authentication) {}
}