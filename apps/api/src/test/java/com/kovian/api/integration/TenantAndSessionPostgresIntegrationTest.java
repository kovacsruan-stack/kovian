package com.kovian.api.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.kovian.api.scheduling.ScheduledSessionController;
import com.kovian.api.kovi.KoviToolController;
import com.kovian.api.billing.SaasBillingController;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kovian.api.booking.PublicBookingController;
import com.kovian.api.customer.CustomerController;
import com.kovian.api.customer.CustomerController.CustomerRequest;
import com.kovian.api.customer.CustomerController.CustomerUpdateRequest;
import com.kovian.api.service.ServiceController;
import com.kovian.api.service.ServiceController.ServiceRequest;
import com.kovian.api.service.ServiceController.ServiceUpdateRequest;
import java.math.BigDecimal;
import com.kovian.api.tenant.TenantBrandingController;
import com.kovian.api.tenant.TenantBrandingController.BrandingView;
import com.kovian.api.tenant.TenantBrandingController.UpdateBrandingRequest;
import com.kovian.api.scheduling.ScheduledSessionController.EnrollmentRequest;
import com.kovian.api.scheduling.ScheduledSessionController.EnrollmentView;
import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantTeamController;
import com.kovian.api.tenant.TenantTeamInvitationController;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import java.time.OffsetDateTime;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.transaction.support.TransactionTemplate;

class TenantAndSessionPostgresIntegrationTest {
    private static final String ISSUER = "https://issuer.integration.test";

    private static DataSource dataSource;
    private JdbcTemplate jdbc;
    private TenantAccessService tenantAccess;
    private TransactionTemplate transactions;

    @BeforeAll
    static void migrateSchema() {
        String url = System.getenv("KOVIAN_TEST_DATABASE_URL");
        String username = System.getenv("KOVIAN_TEST_DATABASE_USERNAME");
        String password = System.getenv("KOVIAN_TEST_DATABASE_PASSWORD");
        boolean databaseConfigured = url != null && !url.isBlank()
                && username != null && !username.isBlank()
                && password != null;
        String setupMessage = "Set KOVIAN_TEST_DATABASE_URL, KOVIAN_TEST_DATABASE_USERNAME and KOVIAN_TEST_DATABASE_PASSWORD to run PostgreSQL integration tests.";
        if ("true".equalsIgnoreCase(System.getenv("CI"))) {
            org.junit.jupiter.api.Assertions.assertTrue(databaseConfigured,
                "CI must configure PostgreSQL integration tests. " + setupMessage);
        } else {
            Assumptions.assumeTrue(databaseConfigured, setupMessage);
        }
        dataSource = new DriverManagerDataSource(url, username, password);
        Flyway.configure()
            .dataSource(dataSource)
            .locations("classpath:db/migration")
            .load()
            .migrate();
    }

    @BeforeEach
    void setUp() {
        jdbc = new JdbcTemplate(dataSource);
        tenantAccess = new TenantAccessService(jdbc);
        transactions = new TransactionTemplate(new DataSourceTransactionManager(dataSource));
    }

    @Test
    void koviCustomerCreateRequiresIndependentApprovalAndIsIdempotent() throws Exception {
        TenantContext requester = createTenant("STAFF");
        String approverSubject = createMember(requester, "OWNER");
        KoviToolController kovi = new KoviToolController(jdbc, tenantAccess, new ObjectMapper());
        var request = new KoviToolController.CreateCustomerToolRequest("kovi-idem-" + UUID.randomUUID(),
            new KoviToolController.CreateCustomerArguments("Kovi Cliente", "kovi@example.test", "11999990000", "Criado sob aprovação"));

        var pending = transactions.execute(status -> kovi.requestCustomerCreate(authentication(requester.subject()), requester.slug(), request));
        assertEquals("PENDING_APPROVAL", pending.status());
        assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM customers WHERE tenant_id = ? AND full_name = ?",
            Integer.class, requester.id(), "Kovi Cliente"));
        var replay = transactions.execute(status -> kovi.requestCustomerCreate(authentication(requester.subject()), requester.slug(), request));
        assertEquals(pending.id(), replay.id());

        var completed = transactions.execute(status -> kovi.approve(authentication(approverSubject), requester.slug(), pending.id()));
        assertEquals("SUCCEEDED", completed.status());
        assertTrue(completed.approvedByMembershipId() != null);
        assertTrue(completed.result() != null);
        assertEquals(1, jdbc.queryForObject("SELECT count(*) FROM customers WHERE tenant_id = ? AND full_name = ?",
            Integer.class, requester.id(), "Kovi Cliente"));
        assertEquals(1, jdbc.queryForObject("SELECT count(*) FROM tenant_audit_events WHERE tenant_id = ? AND action = 'CUSTOMER_CREATED_BY_KOVI' AND resource_id = ?",
            Integer.class, requester.id(), UUID.fromString(com.fasterxml.jackson.databind.json.JsonMapper.builder().build()
                .readTree(completed.result()).get("customerId").asText())));
        assertEquals("SUCCEEDED", transactions.execute(status -> kovi.approve(authentication(approverSubject), requester.slug(), pending.id())).status());
        assertEquals(1, jdbc.queryForObject("SELECT count(*) FROM customers WHERE tenant_id = ? AND full_name = ?",
            Integer.class, requester.id(), "Kovi Cliente"));
    }

    @Test
    void koviRejectsSelfApprovalAndCanRejectWithoutCreatingCustomer() {
        TenantContext requester = createTenant("OWNER");
        String secondOwner = createMember(requester, "ADMIN");
        KoviToolController kovi = new KoviToolController(jdbc, tenantAccess, new ObjectMapper());
        var pending = transactions.execute(status -> kovi.requestCustomerCreate(authentication(requester.subject()), requester.slug(),
            new KoviToolController.CreateCustomerToolRequest("kovi-reject-" + UUID.randomUUID(),
                new KoviToolController.CreateCustomerArguments("Cliente Rejeitado", null, null, null))));
        assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> kovi.approve(authentication(requester.subject()), requester.slug(), pending.id()));
        var rejected = transactions.execute(status -> kovi.reject(authentication(secondOwner), requester.slug(), pending.id()));
        assertEquals("REJECTED", rejected.status());
        assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM customers WHERE tenant_id = ? AND full_name = ?",
            Integer.class, requester.id(), "Cliente Rejeitado"));
    }

    @Test
    void databaseRejectsKoviRunApprovedByItsRequester() {
        TenantContext requester = createTenant("OWNER");
        KoviToolController kovi = new KoviToolController(jdbc, tenantAccess, new ObjectMapper());
        var pending = transactions.execute(status -> kovi.requestCustomerCreate(authentication(requester.subject()), requester.slug(),
            new KoviToolController.CreateCustomerToolRequest("kovi-db-guard-" + UUID.randomUUID(),
                new KoviToolController.CreateCustomerArguments("Guarded customer", null, null, null))));

        assertThrows(org.springframework.dao.DataAccessException.class,
            () -> jdbc.update("""
                UPDATE kovi_tool_runs
                   SET status = 'SUCCEEDED', approved_by_membership_id = requested_by_membership_id,
                       approved_at = now(), completed_at = now(), result = '{}'::jsonb
                 WHERE tenant_id = ? AND id = ?
                """, requester.id(), pending.id()));
        assertThrows(org.springframework.dao.DataAccessException.class,
            () -> jdbc.update("""
                UPDATE kovi_tool_runs SET idempotency_key = '   '
                 WHERE tenant_id = ? AND id = ?
                """, requester.id(), pending.id()));
        assertThrows(org.springframework.dao.DataAccessException.class,
            () -> jdbc.update("""
                UPDATE kovi_tool_runs SET idempotency_key = E'\\t\\n'
                 WHERE tenant_id = ? AND id = ?
                """, requester.id(), pending.id()));
        assertThrows(org.springframework.dao.DataAccessException.class,
            () -> jdbc.update("""
                UPDATE kovi_tool_runs SET request_hash = 'not-a-sha256'
                 WHERE tenant_id = ? AND id = ?
                """, requester.id(), pending.id()));
        assertEquals("PENDING_APPROVAL", jdbc.queryForObject(
            "SELECT status FROM kovi_tool_runs WHERE tenant_id = ? AND id = ?",
            String.class, requester.id(), pending.id()));
    }

    @Test
    void koviIdempotencyKeyCannotBeReusedWithDifferentArguments() {
        TenantContext requester = createTenant("STAFF");
        KoviToolController kovi = new KoviToolController(jdbc, tenantAccess, new ObjectMapper());
        String key = "kovi-conflict-" + UUID.randomUUID();
        transactions.execute(status -> kovi.requestCustomerCreate(authentication(requester.subject()), requester.slug(),
            new KoviToolController.CreateCustomerToolRequest(key,
                new KoviToolController.CreateCustomerArguments("Cliente Um", null, null, null))));
        var error = assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> transactions.execute(status -> kovi.requestCustomerCreate(authentication(requester.subject()), requester.slug(),
                new KoviToolController.CreateCustomerToolRequest(key,
                    new KoviToolController.CreateCustomerArguments("Cliente Dois", null, null, null)))));
        assertEquals(409, error.getStatusCode().value());
    }

    @Test
    void idempotencyReplayCannotExposeAnotherMembersOperation() {
        TenantContext requester = createTenant("STAFF");
        String otherMember = createMember(requester, "STAFF");
        KoviToolController kovi = new KoviToolController(jdbc, tenantAccess, new ObjectMapper());
        String key = "kovi-cross-member-" + UUID.randomUUID();
        var original = transactions.execute(status -> kovi.requestCustomerCreate(authentication(requester.subject()),
            requester.slug(), new KoviToolController.CreateCustomerToolRequest(key,
                new KoviToolController.CreateCustomerArguments("Private operation", null, null, null))));
        assertEquals("PENDING_APPROVAL", original.status());

        var error = assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> transactions.execute(status -> kovi.requestCustomerCreate(authentication(otherMember),
                requester.slug(), new KoviToolController.CreateCustomerToolRequest(key,
                    new KoviToolController.CreateCustomerArguments("Private operation", null, null, null)))));
        assertEquals(409, error.getStatusCode().value());
    }

    @Test
    void concurrentKoviRetriesWithSameIdempotencyKeyCreateOneApprovalRun() throws Exception {
        TenantContext requester = createTenant("STAFF");
        KoviToolController kovi = new KoviToolController(jdbc, tenantAccess, new ObjectMapper());
        String key = "kovi-concurrent-" + UUID.randomUUID();
        var request = new KoviToolController.CreateCustomerToolRequest(key,
            new KoviToolController.CreateCustomerArguments("Concorrente KOVI", null, null, null));
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<KoviToolController.ToolRunView> first = executor.submit(() -> {
                start.await();
                return transactions.execute(status -> kovi.requestCustomerCreate(authentication(requester.subject()), requester.slug(), request));
            });
            Future<KoviToolController.ToolRunView> second = executor.submit(() -> {
                start.await();
                return transactions.execute(status -> kovi.requestCustomerCreate(authentication(requester.subject()), requester.slug(), request));
            });
            start.countDown();
            var firstResult = first.get(20, TimeUnit.SECONDS);
            var secondResult = second.get(20, TimeUnit.SECONDS);
            assertEquals(firstResult.id(), secondResult.id());
            assertEquals(1, jdbc.queryForObject("SELECT count(*) FROM kovi_tool_runs WHERE tenant_id = ? AND idempotency_key = ?",
                Integer.class, requester.id(), key));
        } finally {
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));
        }
    }

    @Test
    void koviRequesterRateLimitBlocksNewRunsButAllowsSafeIdempotentReplay() {
        TenantContext requester = createTenant("STAFF");
        KoviToolController kovi = new KoviToolController(jdbc, tenantAccess, new ObjectMapper());
        KoviToolController.ToolRunView first = null;
        String firstKey = "kovi-rate-" + UUID.randomUUID();
        for (int index = 0; index < 20; index++) {
            String key = index == 0 ? firstKey : "kovi-rate-" + UUID.randomUUID();
            var request = new KoviToolController.CreateCustomerToolRequest(key,
                new KoviToolController.CreateCustomerArguments("Rate Cliente " + index, null, null, null));
            var created = transactions.execute(status -> kovi.requestCustomerCreate(authentication(requester.subject()), requester.slug(), request));
            if (index == 0) first = created;
        }
        var replay = transactions.execute(status -> kovi.requestCustomerCreate(authentication(requester.subject()), requester.slug(),
            new KoviToolController.CreateCustomerToolRequest(firstKey,
                new KoviToolController.CreateCustomerArguments("Rate Cliente 0", null, null, null))));
        assertEquals(first.id(), replay.id());
        var limited = assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> transactions.execute(status -> kovi.requestCustomerCreate(authentication(requester.subject()), requester.slug(),
                new KoviToolController.CreateCustomerToolRequest("kovi-rate-limit-" + UUID.randomUUID(),
                    new KoviToolController.CreateCustomerArguments("Cliente Bloqueado", null, null, null)))));
        assertEquals(429, limited.getStatusCode().value());
    }

    @Test
    void koviRunListingIsTenantScopedAndLimitsNonAdministratorsToTheirOwnRequests() {
        TenantContext tenant = createTenant("STAFF");
        String secondStaffSubject = createMember(tenant, "STAFF");
        String ownerSubject = createMember(tenant, "OWNER");
        TenantContext unrelated = createTenant("OWNER");
        KoviToolController kovi = new KoviToolController(jdbc, tenantAccess, new ObjectMapper());

        var first = transactions.execute(status -> kovi.requestCustomerCreate(authentication(tenant.subject()), tenant.slug(),
            new KoviToolController.CreateCustomerToolRequest("kovi-list-a-" + UUID.randomUUID(),
                new KoviToolController.CreateCustomerArguments("Solicita├º├úo da primeira pessoa", null, null, null))));
        var second = transactions.execute(status -> kovi.requestCustomerCreate(authentication(secondStaffSubject), tenant.slug(),
            new KoviToolController.CreateCustomerToolRequest("kovi-list-b-" + UUID.randomUUID(),
                new KoviToolController.CreateCustomerArguments("Solicita├º├úo da segunda pessoa", null, null, null))));

        var firstStaffRuns = kovi.listRuns(authentication(tenant.subject()), tenant.slug());
        assertEquals(1, firstStaffRuns.size());
        assertEquals(first.id(), firstStaffRuns.get(0).id());
        var secondStaffRuns = kovi.listRuns(authentication(secondStaffSubject), tenant.slug());
        assertEquals(1, secondStaffRuns.size());
        assertEquals(second.id(), secondStaffRuns.get(0).id());
        assertEquals(2, kovi.listRuns(authentication(ownerSubject), tenant.slug()).size());
        assertTrue(kovi.listRuns(authentication(unrelated.subject()), unrelated.slug()).isEmpty());

        var foreignRun = assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> kovi.approve(authentication(unrelated.subject()), unrelated.slug(), first.id()));
        assertEquals(404, foreignRun.getStatusCode().value());
    }

    @Test
    void saasFreePlanSubscriptionIsIdempotentAndPaidCheckoutFailsClosed() {
        TenantContext tenant = createTenant("OWNER");
        SaasBillingController billing = new SaasBillingController(jdbc, tenantAccess);
        assertTrue(billing.plans(authentication(tenant.subject()), tenant.slug()).stream().anyMatch(plan -> "FREE".equals(plan.code())));
        var request = new SaasBillingController.SubscribeRequest("FREE", "saas-free-" + UUID.randomUUID());
        var started = transactions.execute(status -> billing.startSubscription(authentication(tenant.subject()), tenant.slug(), request));
        assertEquals("ACTIVE", started.status());
        assertEquals(0, started.priceAmount().compareTo(BigDecimal.ZERO));
        var replay = transactions.execute(status -> billing.startSubscription(authentication(tenant.subject()), tenant.slug(), request));
        assertEquals(started.id(), replay.id());
        assertEquals(1, billing.current(authentication(tenant.subject()), tenant.slug()).size());
        assertEquals(1, jdbc.queryForObject("SELECT count(*) FROM tenant_audit_events WHERE tenant_id = ? AND action = 'SAAS_SUBSCRIPTION_STARTED'",
            Integer.class, tenant.id()));
        TenantContext unrelatedTenant = createTenant("OWNER");
        assertThrows(org.springframework.dao.DataIntegrityViolationException.class, () -> jdbc.update(
            "INSERT INTO saas_invoices (tenant_id,subscription_id,idempotency_key,amount,currency,status) VALUES (?,?,?,0,'BRL','DRAFT')",
            unrelatedTenant.id(), started.id(), "cross-tenant-invoice-" + UUID.randomUUID()));

        UUID paidPlanId = UUID.randomUUID();
        jdbc.update("INSERT INTO saas_plans (id,code,version,display_name,price_amount,currency,billing_interval,entitlements) VALUES (?,?,2,?, ?, 'BRL','MONTHLY','{}'::jsonb) ON CONFLICT (code, version) DO UPDATE SET price_amount = EXCLUDED.price_amount",
            paidPlanId, "PRO", "Profissional", new BigDecimal("49.9000"));
        var error = assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> transactions.execute(status -> billing.startSubscription(authentication(tenant.subject()), tenant.slug(),
                new SaasBillingController.SubscribeRequest("PRO", "saas-paid-" + UUID.randomUUID()))));
        assertEquals(503, error.getStatusCode().value());
        assertEquals(1, jdbc.queryForObject("SELECT count(*) FROM saas_subscriptions WHERE tenant_id = ?", Integer.class, tenant.id()));
        assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM saas_invoices WHERE tenant_id = ?", Integer.class, tenant.id()));
        var cancelled = transactions.execute(status -> billing.cancelFreeSubscription(authentication(tenant.subject()), tenant.slug()));
        assertEquals("CANCELLED", cancelled.status());
        assertTrue(cancelled.cancelledAt() != null);
        assertEquals(0, billing.current(authentication(tenant.subject()), tenant.slug()).size());
        assertEquals(1, jdbc.queryForObject("SELECT count(*) FROM tenant_audit_events WHERE tenant_id = ? AND action = 'SAAS_SUBSCRIPTION_CANCELLED'",
            Integer.class, tenant.id()));
    }

    @Test
    void saasSubscriptionMutationRequiresOwnerOrAdminRole() {
        TenantContext tenant = createTenant("STAFF");
        SaasBillingController billing = new SaasBillingController(jdbc, tenantAccess);
        var error = assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> transactions.execute(status -> billing.startSubscription(authentication(tenant.subject()), tenant.slug(),
                new SaasBillingController.SubscribeRequest("FREE", "saas-role-" + UUID.randomUUID()))));
        assertEquals(403, error.getStatusCode().value());
        assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM saas_subscriptions WHERE tenant_id = ?", Integer.class, tenant.id()));
    }

    @Test
    void tenantMembershipCannotBeUsedToAccessAnotherTenant() {
        TenantContext tenant = createTenant("MANAGER");
        String otherSlug = "other-" + UUID.randomUUID().toString().substring(0, 8);
        jdbc.update("INSERT INTO tenants (id, slug, display_name) VALUES (?, ?, ?)",
            UUID.randomUUID(), otherSlug, otherSlug);

        TenantMembership membership = tenantAccess.resolveActiveMembership(authentication(tenant.subject()),
            tenant.slug());

        assertEquals(tenant.id(), membership.tenantId());
        assertEquals("MANAGER", membership.role());
        assertThrows(AccessDeniedException.class,
            () -> tenantAccess.resolveActiveMembership(authentication(tenant.subject()), otherSlug));
    }

    @Test
    void currentUserWorkspaceListIncludesOnlyActiveMembershipsForValidatedIdentity() {
        TenantContext owner = createTenant("OWNER");
        UUID userId = jdbc.queryForObject(
            "SELECT id FROM users WHERE identity_issuer = ? AND external_subject = ?",
            UUID.class, ISSUER, owner.subject());

        UUID secondTenantId = UUID.randomUUID();
        String secondSlug = "shared-" + secondTenantId.toString().substring(0, 8);
        jdbc.update("INSERT INTO tenants (id, slug, display_name) VALUES (?, ?, ?)",
            secondTenantId, secondSlug, "Second Workspace");
        jdbc.update("""
            INSERT INTO tenant_memberships (tenant_id, user_id, role, status)
            VALUES (?, ?, 'VIEWER', 'ACTIVE')
            """, secondTenantId, userId);

        UUID suspendedTenantId = UUID.randomUUID();
        String suspendedSlug = "suspended-" + suspendedTenantId.toString().substring(0, 8);
        jdbc.update("INSERT INTO tenants (id, slug, display_name, status) VALUES (?, ?, ?, 'SUSPENDED')",
            suspendedTenantId, suspendedSlug, "Suspended Workspace");
        jdbc.update("""
            INSERT INTO tenant_memberships (tenant_id, user_id, role, status)
            VALUES (?, ?, 'ADMIN', 'ACTIVE')
            """, suspendedTenantId, userId);

        List<TenantAccessService.WorkspaceMembership> workspaces =
            tenantAccess.listActiveMemberships(authentication(owner.subject()));

        assertEquals(2, workspaces.size());
        assertEquals(Set.of(owner.slug(), secondSlug),
            workspaces.stream().map(TenantAccessService.WorkspaceMembership::tenantSlug)
                .collect(java.util.stream.Collectors.toSet()));
        assertEquals(Set.of("OWNER", "VIEWER"),
            workspaces.stream().map(TenantAccessService.WorkspaceMembership::role)
                .collect(java.util.stream.Collectors.toSet()));
    }

    @Test
    void brandingPersistsPerTenantAndCannotBeReadThroughAnotherTenantContext() {
        TenantContext owner = createTenant("OWNER");
        TenantContext other = createTenant("OWNER");
        TenantBrandingController controller = new TenantBrandingController(jdbc, tenantAccess);

        BrandingView saved = controller.update(authentication(owner.subject()), owner.slug(),
            new UpdateBrandingRequest(" Studio Horizonte ", "sh", "#aa22cc"));
        assertEquals("Studio Horizonte", saved.businessName());
        assertEquals("SH", saved.shortName());
        assertEquals("#AA22CC", saved.accentColor());

        BrandingView persisted = controller.get(authentication(owner.subject()), owner.slug());
        assertEquals(saved, persisted);
        BrandingView otherDefaults = controller.get(authentication(other.subject()), other.slug());
        assertEquals(other.slug(), otherDefaults.businessName());
        assertEquals("KO", otherDefaults.shortName());
        assertEquals("#6B5CE7", otherDefaults.accentColor());
        assertEquals(false, otherDefaults.customized());

        assertThrows(AccessDeniedException.class,
            () -> controller.get(authentication(owner.subject()), other.slug()));
        assertEquals(1, jdbc.queryForObject(
            "SELECT COUNT(*) FROM tenant_audit_events WHERE tenant_id = ? AND action = 'TENANT_BRANDING_UPDATED'",
            Integer.class, owner.id()));
    }

    @Test
    void customerAndServiceCatalogAreScopedToAuthenticatedTenant() {
        TenantContext tenant = createTenant("OWNER");
        TenantContext other = createTenant("OWNER");
        CustomerController customers = new CustomerController(jdbc, tenantAccess);
        ServiceController services = new ServiceController(jdbc, tenantAccess);
        JwtAuthenticationToken auth = authentication(tenant.subject());
        JwtAuthenticationToken otherAuth = authentication(other.subject());

        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(auth);
        var customer = customers.create(tenant.slug(),
            new CustomerRequest("  Ana Souza  ", "ana@example.test", "31999990000", "Preferência de contato"));
        assertEquals("Ana Souza", customer.fullName());
        assertEquals("ACTIVE", customer.status());
        var updatedCustomer = customers.update(tenant.slug(), UUID.fromString(customer.id()),
            new CustomerUpdateRequest("Ana Souza", "ana@example.test", "31999990000", "ACTIVE", "Contato por WhatsApp"));
        assertEquals("ACTIVE", updatedCustomer.status());
        assertEquals("Contato por WhatsApp", updatedCustomer.notes());
        assertEquals(1, customers.list(tenant.slug(), null, null, 100, 0).size());
        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(otherAuth);
        assertEquals(0, customers.list(other.slug(), null, null, 100, 0).size());
        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(auth);
        assertEquals(1, customers.list(tenant.slug(), "ana", "ACTIVE", 1, 0).size());
        assertEquals(0, customers.list(tenant.slug(), "ana", "LEAD", 1, 0).size());
        var invalidCustomerFilter = assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> customers.list(tenant.slug(), null, "NOT_A_STATUS", 10, 0));
        assertEquals(400, invalidCustomerFilter.getStatusCode().value());
        var invalidCustomerPage = assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> customers.list(tenant.slug(), null, null, 201, 0));
        assertEquals(400, invalidCustomerPage.getStatusCode().value());

        var service = services.create(tenant.slug(),
            new ServiceRequest("  Atendimento padrão  ", "Descrição", 45, new BigDecimal("85.00"), "brl"));
        assertEquals("Atendimento padrão", service.name());
        assertEquals("BRL", service.currency());
        var updatedService = services.update(tenant.slug(), UUID.fromString(service.id()),
            new ServiceUpdateRequest("Atendimento padrão", "Descrição revisada", 60, new BigDecimal("95.00"), "BRL", true));
        assertEquals(60, updatedService.durationMinutes());
        assertEquals(new BigDecimal("95.00"), updatedService.price());
        var inactiveService = services.create(tenant.slug(),
            new ServiceRequest("Serviço desativado", null, 30, new BigDecimal("25.00"), "BRL"));
        var archivedService = services.update(tenant.slug(), UUID.fromString(inactiveService.id()),
            new ServiceUpdateRequest("Serviço desativado", null, 30, new BigDecimal("25.00"), "BRL", false));
        assertEquals(false, archivedService.active());
        assertEquals(1, services.list(tenant.slug(), "Atendimento", 1, 0).size());
        assertEquals(0, services.list(tenant.slug(), "inexistente", 10, 0).size());
        // Catalog managers need to see inactive services so they can reactivate them.
        assertEquals(2, services.list(tenant.slug(), null, 100, 0).size());
        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(otherAuth);
        assertEquals(0, services.list(other.slug(), null, 100, 0).size());

        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(auth);
        assertThrows(AccessDeniedException.class, () -> customers.list(other.slug(), null, null, 100, 0));
        assertThrows(AccessDeniedException.class, () -> services.list(other.slug(), null, 100, 0));
        assertThrows(AccessDeniedException.class, () -> customers.update(other.slug(), UUID.fromString(customer.id()),
            new CustomerUpdateRequest("Ana Souza", "ana@example.test", "31999990000", "ACTIVE", null)));
        assertThrows(AccessDeniedException.class, () -> services.update(other.slug(), UUID.fromString(service.id()),
            new ServiceUpdateRequest("Atendimento padrão", "Descrição", 45, new BigDecimal("85.00"), "BRL", true)));
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
        assertEquals(2, jdbc.queryForObject(
            "SELECT COUNT(*) FROM tenant_audit_events WHERE tenant_id = ? AND resource_type = 'CUSTOMER'",
            Integer.class, tenant.id()));
        assertEquals(4, jdbc.queryForObject(
            "SELECT COUNT(*) FROM tenant_audit_events WHERE tenant_id = ? AND resource_type = 'SERVICE'",
            Integer.class, tenant.id()));
    }

    @Test
    void teamDirectoryIncludesOnlyVisibleMembershipsFromTheSelectedTenant() {
        TenantContext owner = createTenant("OWNER");
        TenantContext other = createTenant("OWNER");
        UUID invitedUserId = UUID.randomUUID();
        UUID invitedMembershipId = UUID.randomUUID();
        jdbc.update("""
            INSERT INTO users (id, email, display_name, status)
            VALUES (?, ?, ?, 'INVITED')
            """, invitedUserId, invitedUserId + "@invite.integration.test", "Invited colleague");
        jdbc.update("""
            INSERT INTO tenant_memberships (id, tenant_id, user_id, role, status)
            VALUES (?, ?, ?, 'STAFF', 'INVITED')
            """, invitedMembershipId, owner.id(), invitedUserId);
        TenantTeamController controller = new TenantTeamController(jdbc, tenantAccess);

        var members = controller.list(authentication(owner.subject()), owner.slug());
        assertEquals(2, members.size());
        assertEquals(Set.of("OWNER", "STAFF"),
            members.stream().map(TenantTeamController.TeamMemberView::role)
                .collect(java.util.stream.Collectors.toSet()));
        assertEquals(1, members.stream()
            .filter(member -> "INVITED".equals(member.membershipStatus())).count());
        assertEquals(1, controller.list(authentication(other.subject()), other.slug()).size());

        assertThrows(AccessDeniedException.class,
            () -> controller.list(authentication(owner.subject()), other.slug()));
    }

    @Test
    void bookingsAreTenantScopedIdempotentAndRejectOverlaps() {
        TenantContext tenant = createTenant("OWNER");
        TenantContext other = createTenant("OWNER");
        UUID customerId = createCustomer(tenant.id(), "Booking customer");
        UUID serviceId = UUID.randomUUID();
        jdbc.update("""
            INSERT INTO services (id, tenant_id, name, duration_minutes, price, active)
            VALUES (?, ?, ?, 60, 50, TRUE)
            """, serviceId, tenant.id(), "Booking service " + serviceId);
        var controller = new com.kovian.api.booking.BookingController(jdbc, tenantAccess);
        JwtAuthenticationToken auth = authentication(tenant.subject());
        OffsetDateTime startsAt = java.time.LocalDate.now(ZoneOffset.UTC).plusDays(2).atTime(15, 0).atOffset(ZoneOffset.UTC);
        var request = new com.kovian.api.booking.BookingController.CreateBookingRequest(
            customerId, serviceId, startsAt, startsAt.plusHours(1), "First appointment", "request-key-001", List.of());

        var created = transactions.execute(status -> controller.create(auth, tenant.slug(), request));
        var retry = transactions.execute(status -> controller.create(auth, tenant.slug(), request));
        assertEquals(created.id(), retry.id());
        assertEquals("CONFIRMED", created.status());
        assertEquals(1, controller.list(auth, tenant.slug()).size());
        assertEquals(1, controller.listFiltered(auth, tenant.slug(), "booking customer", "CONFIRMED",
            startsAt.minusMinutes(1), startsAt.plusHours(2), 1, 0).size());
        var invalidBookingPage = assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> controller.listFiltered(auth, tenant.slug(), null, null, null, null, 201, 0));
        assertEquals(400, invalidBookingPage.getStatusCode().value());
        assertEquals(0, controller.list(authentication(other.subject()), other.slug()).size());

        var changedRequest = new com.kovian.api.booking.BookingController.CreateBookingRequest(
            customerId, serviceId, startsAt.plusHours(2), startsAt.plusHours(3), "Different appointment", "request-key-001", List.of());
        var idempotencyConflict = assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> transactions.execute(status -> controller.create(auth, tenant.slug(), changedRequest)));
        assertEquals(409, idempotencyConflict.getStatusCode().value());

        var overlappingRequest = new com.kovian.api.booking.BookingController.CreateBookingRequest(
            customerId, serviceId, startsAt.plusMinutes(30), startsAt.plusMinutes(90), null, "request-key-002", List.of());
        var overlapConflict = assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> transactions.execute(status -> controller.create(auth, tenant.slug(), overlappingRequest)));
        assertEquals(409, overlapConflict.getStatusCode().value());

        var cancelled = transactions.execute(status -> controller.cancel(auth, tenant.slug(), created.id()));
        assertEquals("CANCELLED", cancelled.status());
        var replacement = transactions.execute(status -> controller.create(auth, tenant.slug(), overlappingRequest));
        assertEquals("CONFIRMED", replacement.status());

        var completed = transactions.execute(status -> controller.updateStatus(auth, tenant.slug(), replacement.id(),

            new com.kovian.api.booking.BookingController.UpdateBookingStatusRequest(

                com.kovian.api.booking.BookingController.BookingStatus.COMPLETED)));

        assertEquals("COMPLETED", completed.status());

        var repeatedCompletion = transactions.execute(status -> controller.updateStatus(auth, tenant.slug(), replacement.id(),

            new com.kovian.api.booking.BookingController.UpdateBookingStatusRequest(

                com.kovian.api.booking.BookingController.BookingStatus.COMPLETED)));

        assertEquals(completed.id(), repeatedCompletion.id());

        var terminalTransition = assertThrows(org.springframework.web.server.ResponseStatusException.class,

            () -> transactions.execute(status -> controller.updateStatus(auth, tenant.slug(), replacement.id(),

                new com.kovian.api.booking.BookingController.UpdateBookingStatusRequest(

                    com.kovian.api.booking.BookingController.BookingStatus.CONFIRMED))));

        assertEquals(409, terminalTransition.getStatusCode().value());

        var invalidTransition = assertThrows(org.springframework.web.server.ResponseStatusException.class,

            () -> transactions.execute(status -> controller.updateStatus(auth, tenant.slug(), replacement.id(),

                new com.kovian.api.booking.BookingController.UpdateBookingStatusRequest(

                    com.kovian.api.booking.BookingController.BookingStatus.CANCELLED))));

        assertEquals(400, invalidTransition.getStatusCode().value());

        var auditController = new com.kovian.api.tenant.TenantAuditController(jdbc, tenantAccess);
        var auditEvents = auditController.list(auth, tenant.slug(), 100);
        assertEquals(4, auditEvents.size());
        assertEquals(Set.of("BOOKING_CREATED", "BOOKING_CANCELLED", "BOOKING_STATUS_CHANGED"),
            auditEvents.stream().map(com.kovian.api.tenant.TenantAuditController.AuditEventView::action)
                .collect(java.util.stream.Collectors.toSet()));
        assertEquals(0, auditController.list(authentication(other.subject()), other.slug(), 100).size());

        var createdOnly = auditController.list(auth, tenant.slug(), 100, 0, "BOOKING_CREATED", null, null, null);
        assertEquals(2, createdOnly.size());
        var matchingAction = auditController.list(auth, tenant.slug(), 100, 0, "BOOKING_CANCELLED", "BOOKING", null, null);
        assertEquals(1, matchingAction.size());
        var dateWindow = auditController.list(auth, tenant.slug(), 100, 0, null, null,
            OffsetDateTime.parse("2020-01-01T00:00:00Z"), OffsetDateTime.parse("2030-01-01T00:00:00Z"));
        assertEquals(4, dateWindow.size());
        var firstPage = auditController.list(auth, tenant.slug(), 1, 0, null, null, null, null);
        var secondPage = auditController.list(auth, tenant.slug(), 1, 1, null, null, null, null);
        assertEquals(1, firstPage.size());
        assertEquals(1, secondPage.size());
        assertTrue(!firstPage.get(0).id().equals(secondPage.get(0).id()), "Offset pages must not repeat the same event");
    }

    @Test
    void concurrentLegacyBookingsCannotConsumeTheSameSingleCapacitySlot() throws Exception {
        TenantContext tenant = createTenant("OWNER");
        UUID customerA = createCustomer(tenant.id(), "Concurrent booking A");
        UUID customerB = createCustomer(tenant.id(), "Concurrent booking B");
        UUID serviceId = UUID.randomUUID();
        jdbc.update("INSERT INTO services (id, tenant_id, name, duration_minutes, price, active) VALUES (?, ?, ?, 60, 50, TRUE)",
            serviceId, tenant.id(), "Concurrent service " + serviceId);
        var controller = new com.kovian.api.booking.BookingController(jdbc, tenantAccess);
        JwtAuthenticationToken auth = authentication(tenant.subject());
        OffsetDateTime startsAt = OffsetDateTime.now(ZoneOffset.UTC).plusDays(7).withHour(14).withMinute(0).withSecond(0).withNano(0);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> first = pool.submit(() -> createLegacyBookingAfterBarrier(
                ready, start, controller, auth, tenant.slug(), customerA, serviceId, startsAt, "legacy-concurrent-a"));
            Future<Boolean> second = pool.submit(() -> createLegacyBookingAfterBarrier(
                ready, start, controller, auth, tenant.slug(), customerB, serviceId, startsAt, "legacy-concurrent-b"));
            if (!ready.await(10, TimeUnit.SECONDS)) {
                throw new AssertionError("Booking workers did not reach the start barrier");
            }
            start.countDown();
            assertEquals(Set.of(Boolean.TRUE, Boolean.FALSE), Set.of(
                first.get(30, TimeUnit.SECONDS), second.get(30, TimeUnit.SECONDS)));
            assertEquals(1, jdbc.queryForObject("""
                SELECT COUNT(*) FROM bookings WHERE tenant_id = ?
                  AND status IN ('PENDING','CONFIRMED') AND starts_at = ?
                """, Integer.class, tenant.id(), startsAt));
        } finally {
            pool.shutdownNow();
        }
    }

    private boolean createLegacyBookingAfterBarrier(
            CountDownLatch ready, CountDownLatch start,
            com.kovian.api.booking.BookingController controller,
            JwtAuthenticationToken auth, String tenantSlug, UUID customerId,
            UUID serviceId, OffsetDateTime startsAt, String idempotencyKey
    ) throws InterruptedException {
        ready.countDown();
        if (!start.await(10, TimeUnit.SECONDS)) {
            throw new AssertionError("Booking start barrier timed out");
        }
        try {
            transactions.execute(status -> controller.create(auth, tenantSlug,
                new com.kovian.api.booking.BookingController.CreateBookingRequest(
                    customerId, serviceId, startsAt, startsAt.plusHours(1), null, idempotencyKey, List.of())));
            return true;
        } catch (org.springframework.web.server.ResponseStatusException exception) {
            if (exception.getStatusCode().value() == 409) return false;
            throw exception;
        }
    }
    @Test
    void universalResourcesPreventOverlappingReservationsAndStayTenantScoped() {
        TenantContext tenant = createTenant("OWNER");
        TenantContext other = createTenant("OWNER");
        UUID customerA = createCustomer(tenant.id(), "Resource customer A");
        UUID customerB = createCustomer(tenant.id(), "Resource customer B");
        UUID otherCustomer = createCustomer(other.id(), "Other tenant customer");
        UUID serviceA = UUID.randomUUID();
        UUID serviceOther = UUID.randomUUID();
        jdbc.update("INSERT INTO services (id, tenant_id, name, duration_minutes, price, active) VALUES (?, ?, ?, 60, 50, TRUE)", serviceA, tenant.id(), "Resource service " + serviceA);
        jdbc.update("INSERT INTO services (id, tenant_id, name, duration_minutes, price, active) VALUES (?, ?, ?, 60, 50, TRUE)", serviceOther, other.id(), "Other resource service " + serviceOther);
        OffsetDateTime start = OffsetDateTime.now(ZoneOffset.UTC).plusDays(4).withHour(14).withMinute(0).withSecond(0).withNano(0);
        var bookings = new com.kovian.api.booking.BookingController(jdbc, tenantAccess);
        var resources = new com.kovian.api.scheduling.SchedulableResourceController(jdbc, tenantAccess);
        JwtAuthenticationToken auth = authentication(tenant.subject());
        JwtAuthenticationToken otherAuth = authentication(other.subject());
        var professionalA = transactions.execute(status -> resources.create(auth, tenant.slug(),
            new com.kovian.api.scheduling.SchedulableResourceController.CreateResourceRequest("Professional A", "PROFESSIONAL", "Team")));
        var professionalB = transactions.execute(status -> resources.create(auth, tenant.slug(),
            new com.kovian.api.scheduling.SchedulableResourceController.CreateResourceRequest("Professional B", "PROFESSIONAL", "Team")));
        var first = transactions.execute(status -> bookings.create(auth, tenant.slug(), new com.kovian.api.booking.BookingController.CreateBookingRequest(customerA, serviceA, start, start.plusHours(1), null, "resource-booking-a", List.of(professionalA.id()))));
        var overlapping = transactions.execute(status -> bookings.create(auth, tenant.slug(), new com.kovian.api.booking.BookingController.CreateBookingRequest(customerB, serviceA, start.plusMinutes(15), start.plusMinutes(75), null, "resource-booking-b", List.of(professionalB.id()))));
        var otherBooking = transactions.execute(status -> bookings.create(otherAuth, other.slug(), new com.kovian.api.booking.BookingController.CreateBookingRequest(otherCustomer, serviceOther, start, start.plusHours(1), null, "other-resource-booking", List.of())));
        var resource = transactions.execute(status -> resources.create(auth, tenant.slug(), new com.kovian.api.scheduling.SchedulableResourceController.CreateResourceRequest("Sala 1", "ROOM", "Team")));
        var assigned = transactions.execute(status -> resources.assignResources(auth, tenant.slug(), first.id(), new com.kovian.api.scheduling.SchedulableResourceController.AssignResourcesRequest(List.of(resource.id()))));
        assertEquals(1, assigned.size());
        var conflict = assertThrows(org.springframework.web.server.ResponseStatusException.class, () -> transactions.execute(status -> resources.assignResources(auth, tenant.slug(), overlapping.id(), new com.kovian.api.scheduling.SchedulableResourceController.AssignResourcesRequest(List.of(resource.id())))));
        assertEquals(409, conflict.getStatusCode().value());
        assertEquals(0, resources.list(otherAuth, other.slug(), null, false).size());
        var availability = resources.availability(auth, tenant.slug(), start, start.plusMinutes(30), "ROOM");
        assertEquals(1, availability.size());
        assertEquals(false, availability.get(0).available());
        var crossTenant = assertThrows(org.springframework.web.server.ResponseStatusException.class, () -> transactions.execute(status -> resources.assignResources(otherAuth, other.slug(), otherBooking.id(), new com.kovian.api.scheduling.SchedulableResourceController.AssignResourcesRequest(List.of(resource.id())))));
        assertEquals(404, crossTenant.getStatusCode().value());
    }

    @Test
    void bookingCreationReservesProfessionalAtomicallyAndAllowsIndependentProfessionalsInParallel() {
        TenantContext tenant = createTenant("OWNER");
        UUID customerA = createCustomer(tenant.id(), "Atomic booking customer A");
        UUID customerB = createCustomer(tenant.id(), "Atomic booking customer B");
        UUID customerC = createCustomer(tenant.id(), "Atomic booking customer C");
        UUID serviceId = UUID.randomUUID();
        jdbc.update("INSERT INTO services (id, tenant_id, name, duration_minutes, price, active) VALUES (?, ?, ?, 60, 50, TRUE)",
            serviceId, tenant.id(), "Atomic service " + serviceId);
        JwtAuthenticationToken auth = authentication(tenant.subject());
        var resources = new com.kovian.api.scheduling.SchedulableResourceController(jdbc, tenantAccess);
        var professionalA = transactions.execute(status -> resources.create(auth, tenant.slug(),
            new com.kovian.api.scheduling.SchedulableResourceController.CreateResourceRequest("Professional A", "PROFESSIONAL", "Team")));
        var professionalB = transactions.execute(status -> resources.create(auth, tenant.slug(),
            new com.kovian.api.scheduling.SchedulableResourceController.CreateResourceRequest("Professional B", "PROFESSIONAL", "Team")));
        var bookings = new com.kovian.api.booking.BookingController(jdbc, tenantAccess);
        OffsetDateTime start = OffsetDateTime.now(ZoneOffset.UTC).plusDays(5).withHour(14).withMinute(0).withSecond(0).withNano(0);
        var requestA = new com.kovian.api.booking.BookingController.CreateBookingRequest(
            customerA, serviceId, start, start.plusHours(1), "Atomic A", "atomic-booking-a", List.of(professionalA.id()));
        var createdA = transactions.execute(status -> bookings.create(auth, tenant.slug(), requestA));
        var replayA = transactions.execute(status -> bookings.create(auth, tenant.slug(), requestA));
        assertEquals(createdA.id(), replayA.id());
        var mismatchedReplay = assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> transactions.execute(status -> bookings.create(auth, tenant.slug(),
                new com.kovian.api.booking.BookingController.CreateBookingRequest(
                    customerA, serviceId, start, start.plusHours(1), "Atomic A", "atomic-booking-a", List.of()))));
        assertEquals(409, mismatchedReplay.getStatusCode().value());
        assertEquals(1, jdbc.queryForObject("""
            SELECT COUNT(*) FROM booking_resource_assignments WHERE tenant_id = ? AND booking_id = ?
            """, Integer.class, tenant.id(), createdA.id()));
        var conflict = assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> transactions.execute(status -> bookings.create(auth, tenant.slug(),
                new com.kovian.api.booking.BookingController.CreateBookingRequest(
                    customerB, serviceId, start.plusMinutes(15), start.plusMinutes(75), "Conflict", "atomic-booking-b",
                    List.of(professionalA.id())))));
        assertEquals(409, conflict.getStatusCode().value());
        var parallel = transactions.execute(status -> bookings.create(auth, tenant.slug(),
            new com.kovian.api.booking.BookingController.CreateBookingRequest(
                customerC, serviceId, start, start.plusHours(1), "Parallel", "atomic-booking-c",
                List.of(professionalB.id()))));
        assertEquals("CONFIRMED", parallel.status());
        var invalidDuration = assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> transactions.execute(status -> bookings.create(auth, tenant.slug(),
                new com.kovian.api.booking.BookingController.CreateBookingRequest(
                    customerB, serviceId, start.plusDays(2), start.plusDays(2).plusMinutes(30),
                    "Wrong duration", "atomic-booking-duration", List.of(professionalA.id())))));
        assertEquals(400, invalidDuration.getStatusCode().value());
    }

    @Test
    void financeCorrectionIsIdempotentAndOriginalPlusCorrectionNetToZero() {
        TenantContext tenant = createTenant("OWNER");
        enableAdvancedReports(tenant);
        JwtAuthenticationToken auth = authentication(tenant.subject());
        var finance = new com.kovian.api.finance.EnterpriseFinanceController(jdbc, tenantAccess);
        var cash = transactions.execute(status -> finance.createAccount(auth, tenant.slug(),
            new com.kovian.api.finance.EnterpriseFinanceController.CreateFinanceAccountRequest(
                "1000", "Cash", "ASSET", "BRL")));
        var equity = transactions.execute(status -> finance.createAccount(auth, tenant.slug(),
            new com.kovian.api.finance.EnterpriseFinanceController.CreateFinanceAccountRequest(
                "3000", "Equity", "EQUITY", "BRL")));
        OffsetDateTime occurredAt = OffsetDateTime.now(ZoneOffset.UTC).withNano(0);
        var originalRequest = new com.kovian.api.finance.EnterpriseFinanceController.PostJournalRequest(
            "finance-original-001", "Initial capital", "BRL", occurredAt, List.of(
                new com.kovian.api.finance.EnterpriseFinanceController.JournalLineInput(
                    cash.id(), "DEBIT", new BigDecimal("100.0000"), "Cash"),
                new com.kovian.api.finance.EnterpriseFinanceController.JournalLineInput(
                    equity.id(), "CREDIT", new BigDecimal("100.0000"), "Capital")));
        var original = transactions.execute(status -> finance.postJournal(auth, tenant.slug(), originalRequest));
        assertEquals(0, new BigDecimal(finance.balance(auth, tenant.slug(), cash.id()).netDebit())
            .compareTo(new BigDecimal("100.0000")));
        var correctionRequest = new com.kovian.api.finance.EnterpriseFinanceController.ReverseJournalRequest(
            "finance-correction-001", occurredAt.plusMinutes(1), "Incorrect initial entry");
        var correction = transactions.execute(status -> finance.reverseJournal(auth, tenant.slug(), original.id(), correctionRequest));
        var replay = transactions.execute(status -> finance.reverseJournal(auth, tenant.slug(), original.id(), correctionRequest));
        assertEquals(correction.id(), replay.id());
        assertEquals("REVERSED", jdbc.queryForObject(
            "SELECT status FROM finance_journals WHERE tenant_id = ? AND id = ?",
            String.class, tenant.id(), original.id()));
        assertEquals(0, new BigDecimal(finance.balance(auth, tenant.slug(), cash.id()).netDebit())
            .compareTo(BigDecimal.ZERO));
        var originalDetails = finance.journalDetails(auth, tenant.slug(), original.id());
        assertEquals(2, originalDetails.lines().size());
        assertEquals(correction.id(), originalDetails.reversedByJournalId());
        var correctionDetails = finance.journalDetails(auth, tenant.slug(), correction.id());
        assertEquals(2, correctionDetails.lines().size());
        assertEquals(original.id(), correctionDetails.reversesJournalId());
        var trialBalance = finance.trialBalance(auth, tenant.slug());
        assertEquals(2, trialBalance.accounts().size());
        assertEquals(1, trialBalance.currencyTotals().size());
        assertEquals("BRL", trialBalance.currencyTotals().get(0).currency());
        assertEquals(0, new BigDecimal(trialBalance.currencyTotals().get(0).difference()).compareTo(BigDecimal.ZERO));
        assertEquals(0, new BigDecimal(trialBalance.currencyTotals().get(0).totalDebits())
            .compareTo(new BigDecimal(trialBalance.currencyTotals().get(0).totalCredits())));
        var duplicateCorrection = assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> transactions.execute(status -> finance.reverseJournal(auth, tenant.slug(), original.id(),
                new com.kovian.api.finance.EnterpriseFinanceController.ReverseJournalRequest(
                    "finance-correction-002", occurredAt.plusMinutes(2), "Second correction"))));
        assertEquals(409, duplicateCorrection.getStatusCode().value());
    }

    @Test
    void receivablesAndPayablesPostBalancedJournalsAndSupportIdempotentPartialSettlement() {
        TenantContext tenant = createTenant("OWNER");
        enableAdvancedReports(tenant);
        TenantContext other = createTenant("OWNER");
        JwtAuthenticationToken auth = authentication(tenant.subject());
        JwtAuthenticationToken otherAuth = authentication(other.subject());
        var ledger = new com.kovian.api.finance.EnterpriseFinanceController(jdbc, tenantAccess);
        var documents = new com.kovian.api.finance.FinanceDocumentController(jdbc, tenantAccess, ledger);
        var cash = transactions.execute(status -> ledger.createAccount(auth, tenant.slug(),
            new com.kovian.api.finance.EnterpriseFinanceController.CreateFinanceAccountRequest(
                "1000", "Cash", "ASSET", "BRL")));
        var receivableControl = transactions.execute(status -> ledger.createAccount(auth, tenant.slug(),
            new com.kovian.api.finance.EnterpriseFinanceController.CreateFinanceAccountRequest(
                "1100", "Accounts receivable", "ASSET", "BRL")));
        var payableControl = transactions.execute(status -> ledger.createAccount(auth, tenant.slug(),
            new com.kovian.api.finance.EnterpriseFinanceController.CreateFinanceAccountRequest(
                "2000", "Accounts payable", "LIABILITY", "BRL")));
        var revenue = transactions.execute(status -> ledger.createAccount(auth, tenant.slug(),
            new com.kovian.api.finance.EnterpriseFinanceController.CreateFinanceAccountRequest(
                "4000", "Revenue", "REVENUE", "BRL")));
        var expense = transactions.execute(status -> ledger.createAccount(auth, tenant.slug(),
            new com.kovian.api.finance.EnterpriseFinanceController.CreateFinanceAccountRequest(
                "5000", "Expense", "EXPENSE", "BRL")));
        UUID customerId = createCustomer(tenant.id(), "Receivable customer");
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC).withNano(0);
        var receivableRequest = new com.kovian.api.finance.FinanceDocumentController.CreateFinanceDocumentRequest(
            "RECEIVABLE", "document-receivable-001", "INV-001", "Receivable customer", customerId,
            "Monthly service", "BRL", new BigDecimal("100.0000"), LocalDate.now(ZoneOffset.UTC).plusDays(10),
            now, receivableControl.id(), revenue.id());
        var receivable = transactions.execute(status -> documents.create(auth, tenant.slug(), receivableRequest));
        var receivableReplay = transactions.execute(status -> documents.create(auth, tenant.slug(), receivableRequest));
        assertEquals(receivable.id(), receivableReplay.id());
        assertEquals("100.0000", receivable.outstandingAmount());
        var firstSettlementRequest = new com.kovian.api.finance.FinanceDocumentController.SettleFinanceDocumentRequest(
            "document-settle-r-001", new BigDecimal("40.0000"), now.plusMinutes(1), cash.id());
        var firstSettlement = transactions.execute(status -> documents.settle(auth, tenant.slug(), receivable.id(), firstSettlementRequest));
        var firstSettlementReplay = transactions.execute(status -> documents.settle(auth, tenant.slug(), receivable.id(), firstSettlementRequest));
        assertEquals(firstSettlement.id(), firstSettlementReplay.id());
        var mismatchedSettlementReplay = assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> transactions.execute(status -> documents.settle(auth, tenant.slug(), receivable.id(),
                new com.kovian.api.finance.FinanceDocumentController.SettleFinanceDocumentRequest(
                    "document-settle-r-001", new BigDecimal("41.0000"), now.plusMinutes(1), cash.id()))));
        assertEquals(409, mismatchedSettlementReplay.getStatusCode().value());
        var partialReceivable = transactions.execute(status -> documents.list(auth, tenant.slug(), 100, "PARTIALLY_SETTLED"));
        assertEquals(1, partialReceivable.size());
        assertEquals("60.0000", partialReceivable.get(0).outstandingAmount());
        var secondSettlement = transactions.execute(status -> documents.settle(auth, tenant.slug(), receivable.id(),
            new com.kovian.api.finance.FinanceDocumentController.SettleFinanceDocumentRequest(
                "document-settle-r-002", new BigDecimal("60.0000"), now.plusMinutes(2), cash.id())));
        assertEquals(receivable.id(), secondSettlement.documentId());
        assertEquals("SETTLED", transactions.execute(status -> documents.list(auth, tenant.slug(), 100, "SETTLED"))
            .get(0).status());
        var overpayment = assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> transactions.execute(status -> documents.settle(auth, tenant.slug(), receivable.id(),
                new com.kovian.api.finance.FinanceDocumentController.SettleFinanceDocumentRequest(
                    "document-settle-r-over", new BigDecimal("0.01"), now.plusMinutes(3), cash.id()))));
        assertEquals(409, overpayment.getStatusCode().value());

        var payableRequest = new com.kovian.api.finance.FinanceDocumentController.CreateFinanceDocumentRequest(
            "PAYABLE", "document-payable-001", "BILL-001", "Office supplier", null,
            "Office supplies", "BRL", new BigDecimal("70.0000"), LocalDate.now(ZoneOffset.UTC).plusDays(5),
            now, payableControl.id(), expense.id());
        var payable = transactions.execute(status -> documents.create(auth, tenant.slug(), payableRequest));
        transactions.execute(status -> documents.settle(auth, tenant.slug(), payable.id(),
            new com.kovian.api.finance.FinanceDocumentController.SettleFinanceDocumentRequest(
                "document-settle-p-001", new BigDecimal("20.0000"), now.plusMinutes(4), cash.id())));
        var payableFinal = transactions.execute(status -> documents.settle(auth, tenant.slug(), payable.id(),
            new com.kovian.api.finance.FinanceDocumentController.SettleFinanceDocumentRequest(
                "document-settle-p-002", new BigDecimal("50.0000"), now.plusMinutes(5), cash.id())));
        assertEquals("SETTLED", transactions.execute(status -> documents.list(auth, tenant.slug(), 100, "SETTLED"))
            .stream().filter(item -> item.id().equals(payable.id())).findFirst().orElseThrow().status());
        assertEquals(payable.id(), payableFinal.documentId());
        assertEquals(0, new BigDecimal(ledger.trialBalance(auth, tenant.slug()).currencyTotals().get(0).difference())
            .compareTo(BigDecimal.ZERO));
        assertEquals(0, documents.list(otherAuth, other.slug(), 100, null).size());
        var crossTenant = assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> transactions.execute(status -> documents.settle(otherAuth, other.slug(), receivable.id(), firstSettlementRequest)));
        assertEquals(404, crossTenant.getStatusCode().value());
        assertEquals(6, jdbc.queryForObject("""
            SELECT COUNT(*) FROM tenant_audit_events
             WHERE tenant_id = ? AND action IN ('FINANCE_DOCUMENT_CREATED','FINANCE_DOCUMENT_SETTLED')
            """, Integer.class, tenant.id()));
    }

    @Test
    void voidingAnUnsettledDocumentReversesItsAccrualAndIsIdempotent() {
        TenantContext tenant = createTenant("OWNER");
        enableAdvancedReports(tenant);
        JwtAuthenticationToken auth = authentication(tenant.subject());
        var ledger = new com.kovian.api.finance.EnterpriseFinanceController(jdbc, tenantAccess);
        var documents = new com.kovian.api.finance.FinanceDocumentController(jdbc, tenantAccess, ledger);
        var receivableControl = transactions.execute(status -> ledger.createAccount(auth, tenant.slug(),
            new com.kovian.api.finance.EnterpriseFinanceController.CreateFinanceAccountRequest(
                "1100", "Accounts receivable", "ASSET", "BRL")));
        var revenue = transactions.execute(status -> ledger.createAccount(auth, tenant.slug(),
            new com.kovian.api.finance.EnterpriseFinanceController.CreateFinanceAccountRequest(
                "4000", "Revenue", "REVENUE", "BRL")));
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC).withNano(0);
        var document = transactions.execute(status -> documents.create(auth, tenant.slug(),
            new com.kovian.api.finance.FinanceDocumentController.CreateFinanceDocumentRequest(
                "RECEIVABLE", "document-void-test", "INV-VOID", "Test customer", null,
                "Void test", "BRL", new BigDecimal("75.0000"), LocalDate.now(ZoneOffset.UTC).plusDays(5),
                now, receivableControl.id(), revenue.id())));
        var voidRequest = new com.kovian.api.finance.FinanceDocumentController.VoidFinanceDocumentRequest(
            now, "Cancellation requested");
        var voided = transactions.execute(status -> documents.voidDocument(auth, tenant.slug(), document.id(), voidRequest));
        assertEquals("VOID", voided.status());
        assertEquals(document.id(), transactions.execute(status ->
            documents.voidDocument(auth, tenant.slug(), document.id(), voidRequest)).id());
        assertEquals(1, jdbc.queryForObject("""
            SELECT COUNT(*) FROM finance_journal_reversals
             WHERE tenant_id = ? AND original_journal_id = ?
            """, Integer.class, tenant.id(), document.accrualJournalId()));
        assertEquals(0, new BigDecimal(ledger.trialBalance(auth, tenant.slug()).currencyTotals().get(0).difference())
            .compareTo(BigDecimal.ZERO));
        var settlementAfterVoid = assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> transactions.execute(status -> documents.settle(auth, tenant.slug(), document.id(),
                new com.kovian.api.finance.FinanceDocumentController.SettleFinanceDocumentRequest(
                    "settle-voided-document", new BigDecimal("1.0000"), now.plusMinutes(1), receivableControl.id()))));
        assertEquals(409, settlementAfterVoid.getStatusCode().value());
    }

    @Test
    void availabilitySlotsUseTenantHoursTimezoneAndAtomicallyReservedProfessionals() {
        TenantContext tenant = createTenant("OWNER");
        UUID customerId = createCustomer(tenant.id(), "Availability customer");
        UUID serviceId = UUID.randomUUID();
        jdbc.update("INSERT INTO services (id, tenant_id, name, duration_minutes, price, active) VALUES (?, ?, ?, 60, 50, TRUE)",
            serviceId, tenant.id(), "Availability service " + serviceId);
        JwtAuthenticationToken auth = authentication(tenant.subject());
        var availability = new com.kovian.api.scheduling.TenantAvailabilityController(jdbc, tenantAccess);
        var resources = new com.kovian.api.scheduling.SchedulableResourceController(jdbc, tenantAccess);
        var bookings = new com.kovian.api.booking.BookingController(jdbc, tenantAccess);
        ZoneId tenantZone = ZoneId.of("America/Sao_Paulo");
        availability.setTimezone(auth, tenant.slug(),
            new com.kovian.api.scheduling.TenantAvailabilityController.TenantTimezoneInput(tenantZone.getId()));
        LocalDate date = LocalDate.now(tenantZone).plusDays(7);
        availability.replaceHours(auth, tenant.slug(),
            new com.kovian.api.scheduling.TenantAvailabilityController.ReplaceBusinessHoursRequest(List.of(
                new com.kovian.api.scheduling.TenantAvailabilityController.BusinessHoursInput(
                    date.getDayOfWeek().getValue(), true, LocalTime.of(9, 0), LocalTime.of(12, 0), 30, 10))));
        var professional = resources.create(auth, tenant.slug(),
            new com.kovian.api.scheduling.SchedulableResourceController.CreateResourceRequest(
                "Availability professional", "PROFESSIONAL", null));

        var openSlots = availability.availableSlots(auth, tenant.slug(), date, serviceId, null);
        assertEquals(5, openSlots.size());
        assertEquals(professional.id(), openSlots.get(0).resourceId());
        assertEquals(9, openSlots.get(0).startsAt().atZoneSameInstant(tenantZone).getHour());
        assertEquals(0, openSlots.get(0).startsAt().atZoneSameInstant(tenantZone).getMinute());

        var firstSlot = openSlots.get(0);
        var created = transactions.execute(status -> bookings.create(auth, tenant.slug(),
            new com.kovian.api.booking.BookingController.CreateBookingRequest(
                customerId, serviceId, firstSlot.startsAt(), firstSlot.endsAt(), null,
                "availability-slot-booking", List.of(professional.id()))));
        assertEquals("CONFIRMED", created.status());

        var remainingSlots = availability.availableSlots(auth, tenant.slug(), date, serviceId, null);
        assertEquals(2, remainingSlots.size());
        assertTrue(remainingSlots.stream().noneMatch(slot -> slot.startsAt().isBefore(firstSlot.endsAt().plusMinutes(10))));
        assertTrue(remainingSlots.stream().allMatch(slot -> professional.id().equals(slot.resourceId())));
    }

    @Test
    void retentionInsightsExcludeCustomersWithFutureBookingsFromAtRiskCandidates() {
        TenantContext tenant = createTenant("OWNER");
        UUID bookedAgain = createCustomer(tenant.id(), "Booked again");
        UUID noFutureBooking = createCustomer(tenant.id(), "No future booking");
        UUID serviceId = UUID.randomUUID();
        jdbc.update("INSERT INTO services (id, tenant_id, name, duration_minutes, price, active) VALUES (?, ?, ?, 60, 50, TRUE)", serviceId, tenant.id(), "Retention service " + serviceId);
        OffsetDateTime oldStart = OffsetDateTime.now(ZoneOffset.UTC).minusDays(120).withNano(0);
        OffsetDateTime futureStart = OffsetDateTime.now(ZoneOffset.UTC).plusDays(10).withNano(0);
        jdbc.update("INSERT INTO bookings (tenant_id, customer_id, service_id, starts_at, ends_at, status) VALUES (?, ?, ?, ?, ?, 'COMPLETED')", tenant.id(), bookedAgain, serviceId, oldStart, oldStart.plusHours(1));
        jdbc.update("INSERT INTO bookings (tenant_id, customer_id, service_id, starts_at, ends_at, status) VALUES (?, ?, ?, ?, ?, 'CONFIRMED')", tenant.id(), bookedAgain, serviceId, futureStart, futureStart.plusHours(1));
        jdbc.update("INSERT INTO bookings (tenant_id, customer_id, service_id, starts_at, ends_at, status) VALUES (?, ?, ?, ?, ?, 'COMPLETED')", tenant.id(), noFutureBooking, serviceId, oldStart, oldStart.plusHours(1));
        var controller = new com.kovian.api.crm.RetentionInsightsController(jdbc, tenantAccess);
        var overview = controller.getOverview(authentication(tenant.subject()), tenant.slug(), 60, 90, 20);
        assertEquals(2, overview.activeCustomers());
        assertEquals(1, overview.atRisk());
        assertEquals(1, overview.candidates().size());
        org.junit.jupiter.api.Assertions.assertTrue(overview.candidates().get(0).customerName().startsWith("No future booking"));
    }
    @Test
    void sessionCreationRequiresActiveTenantServiceAndActiveStaff() {
        TenantContext tenant = createTenant("MANAGER");
        UUID serviceId = UUID.randomUUID();
        jdbc.update("""
            INSERT INTO services (id, tenant_id, name, duration_minutes, price, active)
            VALUES (?, ?, ?, 45, 0, FALSE)
            """, serviceId, tenant.id(), "Inactive service " + serviceId);
        ScheduledSessionController controller = new ScheduledSessionController(jdbc, tenantAccess);
        JwtAuthenticationToken auth = authentication(tenant.subject());
        OffsetDateTime startsAt = OffsetDateTime.now(ZoneOffset.UTC).plusDays(1).withNano(0);

        var inactiveServiceError = assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> controller.create(auth, tenant.slug(), new ScheduledSessionController.CreateSessionRequest(
                serviceId, null, "Invalid session", startsAt, startsAt.plusHours(1), 10)));
        assertEquals(400, inactiveServiceError.getStatusCode().value());

        jdbc.update("UPDATE services SET active = TRUE WHERE tenant_id = ? AND id = ?",
            tenant.id(), serviceId);
        UUID unknownMembership = UUID.randomUUID();
        var inactiveStaffError = assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> controller.create(auth, tenant.slug(), new ScheduledSessionController.CreateSessionRequest(
                serviceId, unknownMembership, "Invalid staff session", startsAt, startsAt.plusHours(1), 10)));
        assertEquals(400, inactiveStaffError.getStatusCode().value());

        UUID membershipId = jdbc.queryForObject(
            "SELECT id FROM tenant_memberships WHERE tenant_id = ?", UUID.class, tenant.id());
        var created = controller.create(auth, tenant.slug(),
            new ScheduledSessionController.CreateSessionRequest(
                serviceId, membershipId, "Valid session", startsAt, startsAt.plusHours(1), 10));
        assertEquals("SCHEDULED", created.status());
        assertEquals(10, created.capacity());
        assertEquals(1, controller.listFiltered(auth, tenant.slug(), "valid session", "SCHEDULED",
            startsAt.minusMinutes(1), startsAt.plusHours(2), 10, 0).size());
        assertEquals(0, controller.listFiltered(auth, tenant.slug(), "not present", null,
            null, null, 10, 0).size());
        var invalidSessionStatus = assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> controller.listFiltered(auth, tenant.slug(), null, "INVALID", null, null, 10, 0));
        assertEquals(400, invalidSessionStatus.getStatusCode().value());
        var invalidSessionRange = assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> controller.listFiltered(auth, tenant.slug(), null, null, startsAt, startsAt, 10, 0));
        assertEquals(400, invalidSessionRange.getStatusCode().value());
        var invalidSessionPage = assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> controller.listFiltered(auth, tenant.slug(), null, null, null, null, 201, 0));
        assertEquals(400, invalidSessionPage.getStatusCode().value());
        assertEquals(0, controller.listEnrollments(auth, tenant.slug(), created.id()).size());
        assertEquals(1, jdbc.queryForObject(
            "SELECT COUNT(*) FROM tenant_audit_events WHERE tenant_id = ? AND action = 'SESSION_CREATED'",
            Integer.class, tenant.id()));
    }

    @Test
    void inactiveCustomersCannotEnrollInGroupSessions() {
        TenantContext tenant = createTenant("MANAGER");
        UUID customerId = createCustomer(tenant.id(), "Inactive customer");
        jdbc.update("UPDATE customers SET status = 'INACTIVE' WHERE tenant_id = ? AND id = ?",
            tenant.id(), customerId);
        UUID serviceId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();
        OffsetDateTime startsAt = OffsetDateTime.now(ZoneOffset.UTC).plusDays(1).withNano(0);
        jdbc.update("""
            INSERT INTO services (id, tenant_id, name, duration_minutes, price)
            VALUES (?, ?, ?, 60, 0)
            """, serviceId, tenant.id(), "Inactive-customer test service");
        jdbc.update("""
            INSERT INTO scheduled_sessions
                (id, tenant_id, service_id, title, starts_at, ends_at, capacity, status)
            VALUES (?, ?, ?, ?, ?, ?, 5, 'SCHEDULED')
            """, sessionId, tenant.id(), serviceId, "Inactive-customer test", startsAt, startsAt.plusHours(1));

        ScheduledSessionController controller = new ScheduledSessionController(jdbc, tenantAccess);
        JwtAuthenticationToken auth = authentication(tenant.subject());
        var exception = assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> transactions.execute(status -> controller.enroll(auth, tenant.slug(), sessionId,
                new EnrollmentRequest(customerId))));
        assertEquals(409, exception.getStatusCode().value());
        assertEquals(0, jdbc.queryForObject(
            "SELECT COUNT(*) FROM session_enrollments WHERE tenant_id = ? AND session_id = ?",
            Integer.class, tenant.id(), sessionId));
    }

    @Test
    void concurrentEnrollmentsRespectCapacityAndCancellationPromotesWaitlist() throws Exception {
        TenantContext tenant = createTenant("MANAGER");
        UUID customerA = createCustomer(tenant.id(), "Customer A");
        UUID customerB = createCustomer(tenant.id(), "Customer B");
        UUID serviceId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();
        OffsetDateTime startsAt = OffsetDateTime.now(ZoneOffset.UTC).plusDays(1).withNano(0);
        OffsetDateTime endsAt = startsAt.plusHours(1);
        jdbc.update("""
            INSERT INTO services (id, tenant_id, name, duration_minutes, price)
            VALUES (?, ?, ?, ?, ?)
            """, serviceId, tenant.id(), "Group class " + serviceId, 60, 0);
        jdbc.update("""
            INSERT INTO scheduled_sessions
                (id, tenant_id, service_id, title, starts_at, ends_at, capacity, status)
            VALUES (?, ?, ?, ?, ?, ?, ?, 'SCHEDULED')
            """, sessionId, tenant.id(), serviceId, "Concurrency test", startsAt, endsAt, 1);

        ScheduledSessionController controller = new ScheduledSessionController(jdbc, tenantAccess);
        JwtAuthenticationToken auth = authentication(tenant.subject());
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<EnrollmentView> first = pool.submit(() -> enrollAfterBarrier(
                ready, start, controller, auth, tenant.slug(), sessionId, customerA));
            Future<EnrollmentView> second = pool.submit(() -> enrollAfterBarrier(
                ready, start, controller, auth, tenant.slug(), sessionId, customerB));
            if (!ready.await(10, TimeUnit.SECONDS)) {
                throw new AssertionError("Enrollment workers did not reach the start barrier");
            }
            start.countDown();
            EnrollmentView resultA = first.get(30, TimeUnit.SECONDS);
            EnrollmentView resultB = second.get(30, TimeUnit.SECONDS);

            assertEquals(Set.of("BOOKED", "WAITLISTED"), Set.of(resultA.status(), resultB.status()));
            EnrollmentView booked = "BOOKED".equals(resultA.status()) ? resultA : resultB;
            EnrollmentView waiting = "WAITLISTED".equals(resultA.status()) ? resultA : resultB;

            List<ScheduledSessionController.EnrollmentRosterView> roster =
                controller.listEnrollments(auth, tenant.slug(), sessionId);
            assertEquals(2, roster.size());
            assertEquals(Set.of("BOOKED", "WAITLISTED"),
                roster.stream().map(ScheduledSessionController.EnrollmentRosterView::status)
                    .collect(java.util.stream.Collectors.toSet()));

            transactions.executeWithoutResult(status ->
                controller.cancelEnrollment(auth, tenant.slug(), sessionId, booked.id()));

            List<String> finalStatuses = jdbc.query(
                "SELECT status FROM session_enrollments WHERE tenant_id = ? AND session_id = ? AND id = ?",
                (rs, row) -> rs.getString("status"), tenant.id(), sessionId, waiting.id());
            assertEquals(List.of("BOOKED"), finalStatuses);
            Integer bookedCount = jdbc.queryForObject("""
                SELECT COUNT(*) FROM session_enrollments
                 WHERE tenant_id = ? AND session_id = ? AND status IN ('BOOKED', 'ATTENDED')
                """, Integer.class, tenant.id(), sessionId);
            assertEquals(1, bookedCount);
            assertEquals(2, jdbc.queryForObject(
                "SELECT COUNT(*) FROM tenant_audit_events WHERE tenant_id = ? AND action = 'SESSION_ENROLLMENT_CREATED'",
                Integer.class, tenant.id()));
            assertEquals(1, jdbc.queryForObject(
                "SELECT COUNT(*) FROM tenant_audit_events WHERE tenant_id = ? AND action = 'SESSION_ENROLLMENT_CANCELLED'",
                Integer.class, tenant.id()));
            assertEquals(1, jdbc.queryForObject(
                "SELECT COUNT(*) FROM tenant_audit_events WHERE tenant_id = ? AND action = 'SESSION_WAITLIST_PROMOTED'",
                Integer.class, tenant.id()));
        } finally {
            pool.shutdownNow();
        }
    }

    private EnrollmentView enrollAfterBarrier(
            CountDownLatch ready,
            CountDownLatch start,
            ScheduledSessionController controller,
            JwtAuthenticationToken auth,
            String tenantSlug,
            UUID sessionId,
            UUID customerId
    ) throws InterruptedException {
        ready.countDown();
        if (!start.await(10, TimeUnit.SECONDS)) {
            throw new AssertionError("Enrollment start barrier timed out");
        }
        return transactions.execute(status ->
            controller.enroll(auth, tenantSlug, sessionId, new EnrollmentRequest(customerId)));
    }

    @Test
    void publicBookingHoldReservesSlotAndConfirmationCreatesOneTenantScopedBooking() {
        TenantContext tenant = createTenant("OWNER");
        UUID serviceId = UUID.randomUUID();
        jdbc.update("INSERT INTO services (id, tenant_id, name, duration_minutes, price, active) VALUES (?, ?, ?, 60, 75, TRUE)",
            serviceId, tenant.id(), "Public service " + serviceId);
        PublicBookingController controller = new PublicBookingController(jdbc, tenantAccess);
        JwtAuthenticationToken auth = authentication(tenant.subject());

        ResponseStatusException conflict = assertThrows(ResponseStatusException.class, () ->
            transactions.execute(status -> controller.updateSettings(auth, tenant.slug(),
                new PublicBookingController.UpdateSettingsRequest(true, 90, 0, 5))));
        assertEquals(409, conflict.getStatusCode().value());

        LocalDate date = LocalDate.now(ZoneOffset.UTC).plusDays(8);
        jdbc.update("INSERT INTO tenant_business_hours (tenant_id, weekday, is_open, opens_at, closes_at, slot_interval_minutes, buffer_minutes) VALUES (?, ?, TRUE, '09:00', '17:00', 30, 0)",
            tenant.id(), date.getDayOfWeek().getValue());
        OffsetDateTime startsAt = date.atTime(10, 0).atZone(ZoneId.of("America/Sao_Paulo")).toOffsetDateTime();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("198.51.100.77");

        ResponseStatusException gone = assertThrows(ResponseStatusException.class, () ->
            transactions.execute(status -> controller.createHold(tenant.slug(),
                new PublicBookingController.CreateHoldRequest(serviceId, null, startsAt, "Public Customer",
                    "public-customer@example.test", "+15551234567", "public-hold-key-0001"), request)));
        assertEquals(410, gone.getStatusCode().value());

        UUID expiringHoldId = UUID.randomUUID();
        jdbc.update("INSERT INTO public_booking_holds (id, tenant_id, service_id, starts_at, ends_at, customer_name, customer_email, customer_phone, token_hash, status, idempotency_key, expires_at) VALUES (?, ?, ?, now(), now() + interval '1 hour', 'Expiry', 'exp@ex.com', '+5511999999999', ?, 'HELD', 'exp-key', now() - interval '1 minute')",
            expiringHoldId, tenant.id(), serviceId, "a".repeat(64));
        jdbc.update("INSERT INTO public_booking_rate_limits (tenant_id, client_hash, window_started_at, request_count) VALUES (?, ?, now() - interval '2 days', 1)",
            tenant.id(), "a".repeat(64));
        new com.kovian.api.booking.PublicBookingMaintenance(jdbc).cleanupExpiredRecords();
        assertEquals("EXPIRED", jdbc.queryForObject("SELECT status FROM public_booking_holds WHERE tenant_id = ? AND id = ?",
            String.class, tenant.id(), expiringHoldId));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM public_booking_holds WHERE tenant_id = ? AND id = ?",
            Integer.class, tenant.id(), expiringHoldId), "expired hold history is retained");
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM public_booking_rate_limits WHERE tenant_id = ? AND client_hash = ?",
            Integer.class, tenant.id(), "a".repeat(64)));

        // Public booking was retired in favor of authenticated customer portal. Slots endpoint returns 410 GONE.
        MockHttpServletRequest closedDayRequest = new MockHttpServletRequest();
        closedDayRequest.setRemoteAddr("198.51.100.78");
        ResponseStatusException goneSlots = assertThrows(ResponseStatusException.class,
            () -> controller.slots(tenant.slug(), date, serviceId, closedDayRequest));
        assertEquals(410, goneSlots.getStatusCode().value());
    }
    @Test
    void teamInvitationBindsVerifiedOidcIdentityAndCannotBeReplayed() {
        TenantContext owner = createTenant("OWNER");
        TenantTeamInvitationController controller = new TenantTeamInvitationController(jdbc, tenantAccess);
        var created = transactions.execute(status -> controller.create(authentication(owner.subject()), owner.slug(),
            new TenantTeamInvitationController.CreateInvitationRequest("invitee@integration.test", "STAFF"), new MockHttpServletResponse()));
        assertTrue(created != null);
        assertEquals("STAFF", created.role());
        assertTrue(created.invitationToken().length() >= 40);
        assertEquals(64, jdbc.queryForObject(
            "SELECT length(token_hash) FROM tenant_team_invitations WHERE id = ?",
            Integer.class, created.id()));

        JwtAuthenticationToken wrongEmail = verifiedAuthentication("invitee-subject", "someone-else@integration.test");
        ResponseStatusException mismatch = assertThrows(ResponseStatusException.class,
            () -> transactions.execute(status -> controller.redeem(wrongEmail,
                new TenantTeamInvitationController.RedeemInvitationRequest(created.invitationToken()))));
        assertEquals(403, mismatch.getStatusCode().value());

        JwtAuthenticationToken invitedIdentity = verifiedAuthentication("invitee-subject", "invitee@integration.test");
        var redeemed = transactions.execute(status -> controller.redeem(invitedIdentity,
            new TenantTeamInvitationController.RedeemInvitationRequest(created.invitationToken())));
        assertEquals("ACTIVE", redeemed.status());
        assertEquals("STAFF", redeemed.role());
        assertEquals(1, jdbc.queryForObject("""
            SELECT COUNT(*) FROM users u
              JOIN tenant_memberships m ON m.user_id = u.id
             WHERE u.identity_issuer = ? AND u.external_subject = ? AND lower(u.email) = ?
               AND m.tenant_id = ? AND m.role = 'STAFF' AND m.status = 'ACTIVE'
            """, Integer.class, ISSUER, "invitee-subject", "invitee@integration.test", owner.id()));
        assertEquals("ACCEPTED", jdbc.queryForObject(
            "SELECT status FROM tenant_team_invitations WHERE id = ?", String.class, created.id()));

        ResponseStatusException replay = assertThrows(ResponseStatusException.class,
            () -> transactions.execute(status -> controller.redeem(invitedIdentity,
                new TenantTeamInvitationController.RedeemInvitationRequest(created.invitationToken()))));
        assertEquals(409, replay.getStatusCode().value());
    }

    @Test
    void paidPlanTeamSeatLimitIsEnforcedBeforeCreatingInvitation() {
        TenantContext owner = createTenant("OWNER");
        UUID planId = UUID.randomUUID();
        jdbc.update("""
            INSERT INTO saas_plans
                (id, code, version, display_name, description, price_amount, currency, billing_interval, entitlements, active)
            VALUES (?, ?, 1, 'Test seat limit', 'Integration test plan', 49.90, 'BRL', 'MONTHLY', CAST(? AS jsonb), TRUE)
            """, planId, "TEST_SEAT_LIMIT_" + planId.toString().substring(0, 8), "{\"core\":true,\"teamSeats\":1}");
        jdbc.update("INSERT INTO saas_subscriptions (id, tenant_id, plan_id, status) VALUES (?, ?, ?, 'ACTIVE')",
            UUID.randomUUID(), owner.id(), planId);

        TenantTeamInvitationController controller = new TenantTeamInvitationController(jdbc, tenantAccess);
        ResponseStatusException limit = assertThrows(ResponseStatusException.class,
            () -> transactions.execute(status -> controller.create(authentication(owner.subject()), owner.slug(),
                new TenantTeamInvitationController.CreateInvitationRequest("blocked@integration.test", "STAFF"),
                new MockHttpServletResponse())));
        assertEquals(403, limit.getStatusCode().value());
        assertEquals(0, jdbc.queryForObject(
            "SELECT COUNT(*) FROM tenant_team_invitations WHERE tenant_id = ? AND lower(email) = ?",
            Integer.class, owner.id(), "blocked@integration.test"));
    }

    @Test
    void advancedTrialBalanceReportRequiresAdvancedReportsEntitlement() {
        TenantContext owner = createTenant("OWNER");
        UUID planId = UUID.randomUUID();
        jdbc.update("""
            INSERT INTO saas_plans
                (id, code, version, display_name, description, price_amount, currency, billing_interval, entitlements, active)
            VALUES (?, ?, 1, 'Test starter', 'Integration test plan', 49.90, 'BRL', 'MONTHLY',
                    CAST(? AS jsonb), TRUE)
            """, planId, "TEST_REPORT_BASIC_" + planId.toString().substring(0, 8),
            "{\"core\":true,\"teamSeats\":2,\"reports\":\"basic\"}");
        jdbc.update("INSERT INTO saas_subscriptions (id, tenant_id, plan_id, status) VALUES (?, ?, ?, 'ACTIVE')",
            UUID.randomUUID(), owner.id(), planId);

        var controller = new com.kovian.api.finance.EnterpriseFinanceController(jdbc, tenantAccess);
        ResponseStatusException denied = assertThrows(ResponseStatusException.class,
            () -> controller.trialBalance(authentication(owner.subject()), owner.slug()));
        assertEquals(403, denied.getStatusCode().value());
    }

    @Test
    void paidPlanUnitLimitIsEnforcedWhenCreatingResourceInAnotherUnit() {
        TenantContext owner = createTenant("OWNER");
        UUID planId = UUID.randomUUID();
        jdbc.update("""
            INSERT INTO saas_plans
                (id, code, version, display_name, description, price_amount, currency, billing_interval, entitlements, active)
            VALUES (?, ?, 1, 'Test one unit', 'Integration test plan', 49.90, 'BRL', 'MONTHLY',
                    CAST(? AS jsonb), TRUE)
            """, planId, "TEST_UNIT_LIMIT_" + planId.toString().substring(0, 8),
            "{\"core\":true,\"teamSeats\":3,\"units\":1}");
        jdbc.update("INSERT INTO saas_subscriptions (id, tenant_id, plan_id, status) VALUES (?, ?, ?, 'ACTIVE')",
            UUID.randomUUID(), owner.id(), planId);
        jdbc.update("""
            INSERT INTO schedulable_resources (id, tenant_id, name, resource_type, unit_name)
            VALUES (?, ?, 'Existing room', 'ROOM', 'Main')
            """, UUID.randomUUID(), owner.id());

        var controller = new com.kovian.api.scheduling.SchedulableResourceController(jdbc, tenantAccess);
        ResponseStatusException limit = assertThrows(ResponseStatusException.class,
            () -> transactions.execute(status -> controller.create(authentication(owner.subject()), owner.slug(),
                new com.kovian.api.scheduling.SchedulableResourceController.CreateResourceRequest(
                    "Second room", "ROOM", "Branch 2"))));
        assertEquals(403, limit.getStatusCode().value());
        assertEquals(1, jdbc.queryForObject(
            "SELECT COUNT(DISTINCT lower(unit_name)) FROM schedulable_resources WHERE tenant_id = ?",
            Integer.class, owner.id()));
    }

    @Test
    void tenantLogoPersistsAndIsPublicOnlyWhenBookingIsEnabled() throws Exception {
        TenantContext tenant = createTenant("OWNER");
        JwtAuthenticationToken auth = authentication(tenant.subject());
        java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(
            2, 2, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        java.io.ByteArrayOutputStream output = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(image, "png", output);
        byte[] png = output.toByteArray();
        var upload = new org.springframework.mock.web.MockMultipartFile(
            "file", "brand.png", "image/png", png);
        TenantBrandingController branding = new TenantBrandingController(jdbc, tenantAccess);
        var uploaded = transactions.execute(status -> branding.uploadLogo(auth, tenant.slug(), upload));
        assertTrue(uploaded.uploaded());
        assertEquals("image/png", uploaded.mimeType());
        assertEquals(png.length, uploaded.sizeBytes());
        assertEquals(true, branding.get(auth, tenant.slug()).logoUploaded());

        var privateLogo = transactions.execute(status -> branding.getLogo(auth, tenant.slug()));
        assertEquals("image/png", privateLogo.getHeaders().getContentType().toString());
        assertTrue(java.util.Arrays.equals(png, privateLogo.getBody()));

        var publicBranding = new com.kovian.api.tenant.PublicTenantBrandingController(jdbc);
        assertEquals(404, assertThrows(ResponseStatusException.class,
            () -> publicBranding.getLogo(tenant.slug())).getStatusCode().value());
        var publicBooking = new PublicBookingController(jdbc, tenantAccess);
        assertThrows(ResponseStatusException.class, () ->
            transactions.execute(status -> publicBooking.updateSettings(auth, tenant.slug(),
                new PublicBookingController.UpdateSettingsRequest(true, 90, 0, 5))));
        assertEquals(404, assertThrows(ResponseStatusException.class,
            () -> publicBranding.getLogo(tenant.slug())).getStatusCode().value());

        transactions.executeWithoutResult(status -> branding.deleteLogo(auth, tenant.slug()));
        assertEquals(false, branding.get(auth, tenant.slug()).logoUploaded());
        assertEquals(404, assertThrows(ResponseStatusException.class,
            () -> publicBranding.getLogo(tenant.slug())).getStatusCode().value());
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM tenant_audit_events WHERE tenant_id = ? AND action = 'TENANT_LOGO_UPLOADED'",
            Integer.class, tenant.id()));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM tenant_audit_events WHERE tenant_id = ? AND action = 'TENANT_LOGO_DELETED'",
            Integer.class, tenant.id()));
    }

    private static JwtAuthenticationToken verifiedAuthentication(String subject, String email) {
        Jwt token = Jwt.withTokenValue("verified-integration-token")
            .header("alg", "none")
            .issuer(ISSUER)
            .subject(subject)
            .claim("email", email)
            .claim("email_verified", true)
            .claim("name", "Invited integration user")
            .build();
        return new JwtAuthenticationToken(token);
    }

    private TenantContext createTenant(String role) {
        UUID tenantId = UUID.randomUUID();
        String slug = "tenant-" + tenantId.toString().substring(0, 8);
        UUID userId = UUID.randomUUID();
        UUID membershipId = UUID.randomUUID();
        String subject = "subject-" + userId;
        jdbc.update("INSERT INTO tenants (id, slug, display_name) VALUES (?, ?, ?)",
            tenantId, slug, slug);
        jdbc.update("""
            INSERT INTO users (id, email, display_name, identity_issuer, external_subject)
            VALUES (?, ?, ?, ?, ?)
            """, userId, userId + "@integration.test", "Integration user", ISSUER, subject);
        jdbc.update("""
            INSERT INTO tenant_memberships (id, tenant_id, user_id, role, status)
            VALUES (?, ?, ?, ?, 'ACTIVE')
            """, membershipId, tenantId, userId, role);
        jdbc.update("""
            INSERT INTO tenant_timezone_settings (tenant_id, timezone_id, updated_at)
            VALUES (?, 'America/Sao_Paulo', now())
            """, tenantId);
        return new TenantContext(tenantId, slug, subject);
    }

    private void enableAdvancedReports(TenantContext tenant) {
        UUID planId = UUID.randomUUID();
        String planCode = "TEST_ADVANCED_" + planId.toString().substring(0, 8);
        jdbc.update("""
            INSERT INTO saas_plans
                (id, code, version, display_name, description, price_amount, currency, billing_interval, entitlements, active)
            VALUES (?, ?, 1, 'Integration advanced plan', 'Test-only finance report access',
                    0, 'BRL', 'MONTHLY',
                    '{"core":true,"teamSeats":100,"units":100,"reports":"advanced","finance":"advanced","automations":"advanced"}'::jsonb,
                    TRUE)
            """, planId, planCode);
        jdbc.update("INSERT INTO saas_subscriptions (id, tenant_id, plan_id, status) VALUES (?, ?, ?, 'ACTIVE')",
            UUID.randomUUID(), tenant.id(), planId);
    }

    private String createMember(TenantContext tenant, String role) {
        UUID userId = UUID.randomUUID(); UUID membershipId = UUID.randomUUID();
        String subject = "subject-" + userId;
        jdbc.update("INSERT INTO users (id, email, display_name, identity_issuer, external_subject) VALUES (?, ?, ?, ?, ?)",
            userId, userId + "@integration.test", "KOVI approver", ISSUER, subject);
        jdbc.update("INSERT INTO tenant_memberships (id, tenant_id, user_id, role, status) VALUES (?, ?, ?, ?, 'ACTIVE')",
            membershipId, tenant.id(), userId, role);
        return subject;
    }

    private UUID createCustomer(UUID tenantId, String name) {
        UUID customerId = UUID.randomUUID();
        jdbc.update("INSERT INTO customers (id, tenant_id, full_name) VALUES (?, ?, ?)",
            customerId, tenantId, name + " " + customerId.toString().substring(0, 8));
        return customerId;
    }

    private static JwtAuthenticationToken authentication(String subject) {
        Jwt token = Jwt.withTokenValue("integration-token")
            .header("alg", "none")
            .issuer(ISSUER)
            .subject(subject)
            .build();
        return new JwtAuthenticationToken(token);
    }

    @Test
    void platformAdminV23MigrationBootstrapLoginAndAuditImmutabilityWorkInRealPostgres() {
        jdbc.execute("ALTER TABLE platform_audit_events DISABLE TRIGGER trg_platform_audit_events_immutable");
        jdbc.update("DELETE FROM platform_audit_events");
        jdbc.update("DELETE FROM platform_admin_sessions");
        jdbc.update("DELETE FROM platform_admin_rate_limits");
        jdbc.update("DELETE FROM platform_admins");
        jdbc.execute("ALTER TABLE platform_audit_events ENABLE TRIGGER trg_platform_audit_events_immutable");

        var rateLimiter = new com.kovian.api.admin.PlatformAdminRateLimiter(jdbc);
        var bootstrapSecret = "test-bootstrap-secret-token-2026";
        var authService = new com.kovian.api.admin.PlatformAdminAuthService(
            jdbc,
            rateLimiter,
            new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder(4),
            new com.fasterxml.jackson.databind.ObjectMapper(),
            bootstrapSecret,
            8
        );
        var adminController = new com.kovian.api.admin.PlatformAdminController(
            jdbc,
            authService,
            new com.fasterxml.jackson.databind.ObjectMapper(),
            ISSUER,
            "https://kovian.app",
            "sk_test_123",
            false,
            false
        );

        var initialStatus = adminController.bootstrapStatus();
        assertEquals(false, initialStatus.initialized());
        assertTrue(initialStatus.bootstrapAvailable());
        assertEquals(true, initialStatus.bootstrapTokenRequired());
        assertEquals("kovacsruan@gmail.com", initialStatus.authorizedBootstrapEmail());

        var httpReq = new org.springframework.mock.web.MockHttpServletRequest("POST", "/api/admin/auth/bootstrap");
        httpReq.setRemoteAddr("127.0.0.1");

        var unauthorizedEmail = assertThrows(
            org.springframework.web.server.ResponseStatusException.class,
            () -> transactions.execute(status -> adminController.bootstrap(
                new com.kovian.api.admin.PlatformAdminController.BootstrapAdminRequest(
                    bootstrapSecret,
                    "intruder@example.com",
                    "Intruder",
                    "Str0ng!Pass#2026"
                ),
                httpReq
            ))
        );
        assertEquals(403, unauthorizedEmail.getStatusCode().value());

        var bootstrapped = transactions.execute(status -> adminController.bootstrap(
            new com.kovian.api.admin.PlatformAdminController.BootstrapAdminRequest(
                bootstrapSecret,
                "kovacsruan@gmail.com",
                "Ruan Kovacs",
                "Kovian!Ruan#2026"
            ),
            httpReq
        ));
        assertTrue(bootstrapped != null);
        assertEquals("kovacsruan@gmail.com", bootstrapped.admin().email());
        assertEquals("Ruan Kovacs", bootstrapped.admin().displayName());
        assertEquals("PLATFORM_ADMIN", bootstrapped.admin().role());

        var postBootstrapStatus = adminController.bootstrapStatus();
        assertTrue(postBootstrapStatus.initialized());
        assertEquals(false, postBootstrapStatus.bootstrapAvailable());

        var loginResp = transactions.execute(status -> adminController.login(
            new com.kovian.api.admin.PlatformAdminController.AdminLoginRequest(
                "kovacsruan@gmail.com",
                "Kovian!Ruan#2026"
            ),
            httpReq
        ));
        assertTrue(loginResp != null);
        var principalOpt = authService.authenticateSessionToken(loginResp.token());
        assertTrue(principalOpt.isPresent());
        var adminAuth = new com.kovian.api.admin.PlatformAdminAuthService.PlatformAdminAuthenticationToken(
            principalOpt.get(),
            loginResp.token()
        );

        var overview = adminController.overview(adminAuth);
        assertTrue(overview.activePlatformAdmins() >= 1);
        assertTrue(!adminController.listAdminUsers(adminAuth).isEmpty());
        assertTrue(!adminController.listAuditEvents(adminAuth, null, 20, 0).isEmpty());
        assertTrue(!adminController.getSettings(adminAuth).settings().isEmpty());

        TenantContext tenantOwner = createTenant("OWNER");
        JwtAuthenticationToken tenantOwnerJwt = authentication(tenantOwner.subject());
        assertThrows(
            org.springframework.security.access.AccessDeniedException.class,
            () -> adminController.overview(tenantOwnerJwt)
        );

        assertThrows(
            org.springframework.dao.DataAccessException.class,
            () -> jdbc.update("DELETE FROM platform_audit_events")
        );
    }

    private record TenantContext(UUID id, String slug, String subject) {}
}
