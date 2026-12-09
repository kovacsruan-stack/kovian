package com.kovian.api.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovian.api.billing.SaasPlanEntitlements;
import com.kovian.api.booking.BookingController;
import com.kovian.api.booking.MakeupCreditController;
import com.kovian.api.customer.CustomerAuthService;
import com.kovian.api.customer.CustomerController;
import com.kovian.api.customer.CustomerPortalController;
import com.kovian.api.customer.CustomerPortalRateLimiter;
import com.kovian.api.kovi.GeminiExtractionResult;
import com.kovian.api.kovi.GeminiService;
import com.kovian.api.kovi.KoviAiAssistantController;
import com.kovian.api.scheduling.SchedulableResourceController;
import com.kovian.api.service.ServiceController;
import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantBusinessProfileController;
import com.kovian.api.tenant.TenantOnboardingPreferencesController;
import com.kovian.api.tenant.TenantTeamController;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

/**
 * End-to-end commercial product lifecycle & multi-tenant security verification
 * executing directly against a real PostgreSQL 16 database.
 */
class CommercialProductLifecycleIntegrationTest {
    private static final String ISSUER = "https://auth.commercial.test";

    private static DataSource dataSource;
    private JdbcTemplate jdbc;
    private TenantAccessService tenantAccess;
    private TransactionTemplate transactions;
    private SaasPlanEntitlements entitlements;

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
            assertTrue(databaseConfigured, "CI must configure PostgreSQL integration tests. " + setupMessage);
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
        entitlements = new SaasPlanEntitlements(jdbc);
    }

    @Test
    @DisplayName("Fase 15: Simulação completa da jornada comercial de uma empresa de serviços")
    void testCompleteCommercialJourneyLifecycle() {
        // 1. Cadastro e Setup Inicial do Workspace
        TenantContext org = createTenant("OWNER");
        JwtAuthenticationToken ownerAuth = authentication(org.subject());
        SecurityContextHolder.getContext().setAuthentication(ownerAuth);

        var onboardingCtrl = new TenantOnboardingPreferencesController(jdbc, tenantAccess);
        var prefReq = new TenantOnboardingPreferencesController.UpdateOnboardingPreferences(
            true, true, 2
        );
        var prefs = transactions.execute(status -> onboardingCtrl.update(ownerAuth, org.slug(), prefReq));
        assertNotNull(prefs);
        assertTrue(prefs.initialized());

        var profileCtrl = new TenantBusinessProfileController(jdbc, tenantAccess);
        var profReq = new TenantBusinessProfileController.UpdateBusinessProfileRequest(
            "FITNESS", "11988887777", "https://ironforce.com.br", "America/Sao_Paulo"
        );
        var profile = transactions.execute(status -> profileCtrl.update(ownerAuth, org.slug(), profReq));
        assertNotNull(profile);
        assertEquals("FITNESS", profile.businessType());

        // 2. Cadastro do Catálogo: Serviços, Equipe e Recursos
        var serviceCtrl = new ServiceController(jdbc, tenantAccess);
        var svcReq = new ServiceController.ServiceRequest(
            "Personal Training 60m", "Treinamento individual", 60, new BigDecimal("150.00"), "BRL"
        );
        var service = transactions.execute(status -> serviceCtrl.create(org.slug(), svcReq));
        assertNotNull(service);
        assertEquals("Personal Training 60m", service.name());
        UUID serviceId = UUID.fromString(service.id());

        var resourceCtrl = new SchedulableResourceController(jdbc, tenantAccess);
        var resReq = new SchedulableResourceController.CreateResourceRequest(
            "Sala de Musculação", "ROOM", "Unidade Principal"
        );
        var resource = transactions.execute(status -> resourceCtrl.create(ownerAuth, org.slug(), resReq));
        assertNotNull(resource);

        var teamCtrl = new TenantTeamController(jdbc, tenantAccess);
        createMember(org, "STAFF");
        var staffList = teamCtrl.list(ownerAuth, org.slug());
        assertTrue(staffList.stream().anyMatch(m -> "STAFF".equals(m.role())));

        // 3. Cadastro de Cliente
        var customerCtrl = new CustomerController(jdbc, tenantAccess);
        var custReq = new CustomerController.CustomerRequest(
            "Mariana Silva", "mariana.silva@exemplo.com", "11999991111", "Cliente VIP"
        );
        var customer = transactions.execute(status -> customerCtrl.create(org.slug(), custReq));
        assertNotNull(customer);
        assertEquals("Mariana Silva", customer.fullName());
        UUID customerId = UUID.fromString(customer.id());

        // 4. Ciclo de Agendamento: Criar, Concluir e Cancelar
        var bookingCtrl = new BookingController(jdbc, tenantAccess);
        OffsetDateTime startsAt = OffsetDateTime.now(ZoneOffset.UTC).plusDays(3).withHour(14).withMinute(0).withSecond(0).withNano(0);
        OffsetDateTime endsAt = startsAt.plusMinutes(60);

        var bookReq = new BookingController.CreateBookingRequest(
            customerId, serviceId, startsAt, endsAt, "Primeira sessão de treino", "idem-booking-01", List.of()
        );
        var booking = transactions.execute(status -> bookingCtrl.create(ownerAuth, org.slug(), bookReq));
        assertNotNull(booking);
        assertEquals("CONFIRMED", booking.status());

        // Concluir agendamento
        var updateStatusReq = new BookingController.UpdateBookingStatusRequest(BookingController.BookingStatus.COMPLETED);
        var concluded = transactions.execute(status -> bookingCtrl.updateStatus(ownerAuth, org.slug(), booking.id(), updateStatusReq));
        assertEquals("COMPLETED", concluded.status());

        // Criar um segundo agendamento para testar cancelamento e liberação
        OffsetDateTime startsAt2 = startsAt.plusDays(1);
        OffsetDateTime endsAt2 = startsAt2.plusMinutes(60);
        var bookReq2 = new BookingController.CreateBookingRequest(
            customerId, serviceId, startsAt2, endsAt2, "Segunda sessão para cancelamento", "idem-booking-02", List.of()
        );
        var booking2 = transactions.execute(status -> bookingCtrl.create(ownerAuth, org.slug(), bookReq2));
        assertEquals("CONFIRMED", booking2.status());

        // Cancelar agendamento e verificar liberação
        var cancelled = transactions.execute(status -> bookingCtrl.cancel(ownerAuth, org.slug(), booking2.id()));
        assertEquals("CANCELLED", cancelled.status());

        // 5. Credenciais do Portal do Cliente e Make-up Credits
        var authService = new CustomerAuthService(jdbc, "", "");
        var portalRateLimiter = new CustomerPortalRateLimiter(jdbc);
        var portalCtrl = new CustomerPortalController(jdbc, tenantAccess, portalRateLimiter, authService);

        var invite = transactions.execute(status -> portalCtrl.invite(org.slug(), customerId));
        assertNotNull(invite);
        assertNotNull(invite.invitationToken());

        // Ativação da senha pelo cliente
        var actReq = new CustomerPortalController.ActivateInvitationRequest(invite.invitationToken(), "SenhaForte@2026", "Mariana Silva");
        var actResp = transactions.execute(status -> portalCtrl.activateInvitation(actReq));
        assertNotNull(actResp);
        assertNotNull(actResp.token());

        // Login do cliente no portal
        var loginReq = new CustomerPortalController.CustomerLoginRequest(
            "mariana.silva@exemplo.com", "SenhaForte@2026"
        );
        var sessionResp = transactions.execute(status -> portalCtrl.login(loginReq, new MockHttpServletRequest()));
        assertNotNull(sessionResp);
        assertNotNull(sessionResp.token());

        // Concessão de crédito de reposição e consulta pelo portal
        var creditCtrl = new MakeupCreditController(jdbc, tenantAccess);
        var grantReq = new MakeupCreditController.GrantRequest(
            1, "Crédito por remarcação técnica", "idem-grant-technical-01"
        );
        var creditView = transactions.execute(status -> creditCtrl.grant(org.slug(), customerId, grantReq));
        assertEquals(1, creditView.quantity());

        var portalCredits = portalCtrl.makeupCredits(org.slug(), sessionResp.token());
        assertNotNull(portalCredits);
        assertEquals(1, portalCredits.balance());

        // 6. Planos SaaS e Governança de Limites
        createMember(org, "STAFF");
        // Tentativa de convite além do limite da conta gratuita
        assertThrows(ResponseStatusException.class, () -> entitlements.requireSeatAvailableForInvitation(org.id()));

        // Upgrade de plano simulado: PRO concede 5 assentos e cotas de IA
        UUID proPlanId = UUID.randomUUID();
        String proPlanCode = "PRO_" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        jdbc.update("""
            INSERT INTO saas_plans (id, code, version, display_name, description, price_amount, currency, billing_interval, entitlements, active)
            VALUES (?, ?, 1, 'Kovian Pro', 'Plano em homologação', 99.90, 'BRL', 'MONTHLY',
                    '{"core":true,"teamSeats":5,"units":2,"reports":"managerial","aiMonthlyAllowance":100}'::jsonb, TRUE)
            """, proPlanId, proPlanCode);
        jdbc.update("""
            INSERT INTO saas_subscriptions (id, tenant_id, plan_id, status)
            VALUES (?, ?, ?, 'ACTIVE')
            """, UUID.randomUUID(), org.id(), proPlanId);

        // Com o plano PRO ativo, o limite de assentos passa a 5 e a validação permite novo membro:
        entitlements.requireSeatAvailableForInvitation(org.id());

        // Simulação de inadimplência (past_due) e cancelamento
        jdbc.update("UPDATE saas_subscriptions SET status = 'PAST_DUE' WHERE tenant_id = ?", org.id());
        assertThrows(ResponseStatusException.class, () -> entitlements.requireSeatAvailableForInvitation(org.id()));

        jdbc.update("UPDATE saas_subscriptions SET status = 'CANCELLED', cancelled_at = now() WHERE tenant_id = ?", org.id());
        assertEquals("CANCELLED", jdbc.queryForObject("SELECT status FROM saas_subscriptions WHERE tenant_id = ?", String.class, org.id()));
    }

    @Test
    @DisplayName("Fase 15: Isolamento multi-tenant estrito entre duas organizações independentes (Org Alpha vs Org Beta)")
    void testMultiTenantSecurityIsolationStrictNegativeMatrix() {
        TenantContext alpha = createTenant("OWNER");
        TenantContext beta = createTenant("OWNER");

        JwtAuthenticationToken alphaAuth = authentication(alpha.subject());
        JwtAuthenticationToken betaAuth = authentication(beta.subject());

        var customerCtrl = new CustomerController(jdbc, tenantAccess);
        var serviceCtrl = new ServiceController(jdbc, tenantAccess);
        var bookingCtrl = new BookingController(jdbc, tenantAccess);

        // Criar dados privados no Tenant Beta
        SecurityContextHolder.getContext().setAuthentication(betaAuth);
        var betaCustReq = new CustomerController.CustomerRequest("Cliente Exclusivo Beta", "beta@empresa.test", "11911112222", null);
        var betaCustomer = transactions.execute(status -> customerCtrl.create(beta.slug(), betaCustReq));
        UUID betaCustomerId = UUID.fromString(betaCustomer.id());

        var betaSvcReq = new ServiceController.ServiceRequest("Serviço Confidencial Beta", "Descrição Beta", 45, new BigDecimal("200.00"), "BRL");
        var betaService = transactions.execute(status -> serviceCtrl.create(beta.slug(), betaSvcReq));
        UUID betaServiceId = UUID.fromString(betaService.id());

        OffsetDateTime startsAt = OffsetDateTime.now(ZoneOffset.UTC).plusDays(2).withHour(14).withMinute(0).withSecond(0).withNano(0);
        var betaBookReq = new BookingController.CreateBookingRequest(
            betaCustomerId, betaServiceId, startsAt, startsAt.plusMinutes(45), "Nota Beta", "beta-key-01", List.of()
        );
        var betaBooking = transactions.execute(status -> bookingCtrl.create(betaAuth, beta.slug(), betaBookReq));
        UUID betaBookingId = betaBooking.id();

        // TENTATIVAS DE ATAQUE / MANIPULAÇÃO DO TENANT ALPHA CONTRA O TENANT BETA:
        SecurityContextHolder.getContext().setAuthentication(alphaAuth);

        // 1. Alpha tenta alterar cliente do Beta pelo slug do Alpha com ID do Beta -> 404 NOT FOUND
        var updateReq = new CustomerController.CustomerUpdateRequest("Novo Nome", "hacked@alpha.test", "11999999999", "ACTIVE", null);
        assertThrows(ResponseStatusException.class, () -> customerCtrl.update(alpha.slug(), betaCustomerId, updateReq));

        // 2. Alpha tenta alterar serviço do Beta pelo slug do Alpha -> 404 NOT FOUND
        var updateSvcReq = new ServiceController.ServiceUpdateRequest("Novo Nome", "Desc", 30, new BigDecimal("10.00"), "BRL", true);
        assertThrows(ResponseStatusException.class, () -> serviceCtrl.update(alpha.slug(), betaServiceId, updateSvcReq));

        // 3. Alpha tenta enviar requisição diretamente para o slug do Beta usando token do Alpha -> 403 ACCESS DENIED
        assertThrows(AccessDeniedException.class, () -> customerCtrl.list(beta.slug(), null, null, 10, 0));
        assertThrows(AccessDeniedException.class, () -> bookingCtrl.list(alphaAuth, beta.slug()));
        assertThrows(AccessDeniedException.class, () -> serviceCtrl.list(beta.slug(), null, 10, 0));

        // 4. Isolamento de Listagens e Filtros: Listagem do Alpha não retorna NENHUM registro do Beta
        var alphaCustomers = customerCtrl.list(alpha.slug(), null, null, 50, 0);
        assertTrue(alphaCustomers.stream().noneMatch(c -> c.id().equals(betaCustomer.id())));
    }

    @Test
    @DisplayName("Fase 15: Concorrência e prevenção rigorosa de overbooking em um mesmo horário/recurso")
    void testDoubleBookingConcurrencyProtection() throws Exception {
        TenantContext tenant = createTenant("OWNER");
        JwtAuthenticationToken auth = authentication(tenant.subject());
        SecurityContextHolder.getContext().setAuthentication(auth);

        var customerCtrl = new CustomerController(jdbc, tenantAccess);
        var serviceCtrl = new ServiceController(jdbc, tenantAccess);
        var bookingCtrl = new BookingController(jdbc, tenantAccess);

        var cust1 = transactions.execute(status -> customerCtrl.create(tenant.slug(),
            new CustomerController.CustomerRequest("Aluno 1", "aluno1@test.com", "11911111111", null)));
        var cust2 = transactions.execute(status -> customerCtrl.create(tenant.slug(),
            new CustomerController.CustomerRequest("Aluno 2", "aluno2@test.com", "11922222222", null)));

        var service = transactions.execute(status -> serviceCtrl.create(tenant.slug(),
            new ServiceController.ServiceRequest("Sessão Exclusiva", "Desc", 60, new BigDecimal("100.00"), "BRL")));

        UUID c1Id = UUID.fromString(cust1.id());
        UUID c2Id = UUID.fromString(cust2.id());
        UUID sId = UUID.fromString(service.id());

        OffsetDateTime startsAt = OffsetDateTime.now(ZoneOffset.UTC).plusDays(5).withHour(14).withMinute(0).withSecond(0).withNano(0);
        OffsetDateTime endsAt = startsAt.plusMinutes(60);

        // Duas threads simultâneas tentam agendar exatamente o mesmo serviço/horário
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch startGate = new CountDownLatch(1);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger conflictCount = new AtomicInteger(0);

        Runnable attempt1 = () -> {
            try {
                startGate.await();
                transactions.execute(status -> bookingCtrl.create(auth, tenant.slug(), new BookingController.CreateBookingRequest(
                    c1Id, sId, startsAt, endsAt, "Reserva Concorrente 1", "key-conc-01", List.of()
                )));
                successCount.incrementAndGet();
            } catch (ResponseStatusException e) {
                if (e.getStatusCode().value() == 409) conflictCount.incrementAndGet();
            } catch (Exception e) {
                if (e instanceof ResponseStatusException rse && rse.getStatusCode().value() == 409) {
                    conflictCount.incrementAndGet();
                } else if (e.getCause() instanceof ResponseStatusException rse && rse.getStatusCode().value() == 409) {
                    conflictCount.incrementAndGet();
                }
            }
        };

        Runnable attempt2 = () -> {
            try {
                startGate.await();
                transactions.execute(status -> bookingCtrl.create(auth, tenant.slug(), new BookingController.CreateBookingRequest(
                    c2Id, sId, startsAt, endsAt, "Reserva Concorrente 2", "key-conc-02", List.of()
                )));
                successCount.incrementAndGet();
            } catch (ResponseStatusException e) {
                if (e.getStatusCode().value() == 409) conflictCount.incrementAndGet();
            } catch (Exception e) {
                if (e instanceof ResponseStatusException rse && rse.getStatusCode().value() == 409) {
                    conflictCount.incrementAndGet();
                } else if (e.getCause() instanceof ResponseStatusException rse && rse.getStatusCode().value() == 409) {
                    conflictCount.incrementAndGet();
                }
            }
        };

        Future<?> f1 = pool.submit(attempt1);
        Future<?> f2 = pool.submit(attempt2);
        startGate.countDown();

        f1.get(5, TimeUnit.SECONDS);
        f2.get(5, TimeUnit.SECONDS);
        pool.shutdown();

        // Exatamente um agendamento deve vencer e o outro deve receber 409 Conflito
        assertEquals(1, successCount.get(), "Apenas uma reserva simultânea deve ser confirmada no mesmo slot");
        assertEquals(1, conflictCount.get(), "A reserva concorrente conflitante deve ser rejeitada com 409");
    }

    @Test
    @DisplayName("Fase 15: Proteção de custos e limites de cota de IA por organização")
    void testAiCostAndTenantQuotaProtection() {
        TenantContext orgA = createTenant("STAFF");
        TenantContext orgB = createTenant("STAFF");

        var geminiMock = mock(GeminiService.class);
        when(geminiMock.isConfigured()).thenReturn(true);
        when(geminiMock.getModel()).thenReturn("gemini-3.8-flash");
        when(geminiMock.extractCustomerIntent(anyString()))
            .thenReturn(GeminiExtractionResult.success(
                new GeminiExtractionResult.CustomerDraft("Draft Name", "draft@test.com", "11999998888", null), "{}"
            ));

        var assistantCtrl = new KoviAiAssistantController(geminiMock, tenantAccess, jdbc, entitlements);

        // 1. Organização no plano FREE tem 0 quota de IA -> Falha com 403 Forbidden
        var req = new KoviAiAssistantController.ExtractCustomerRequest("Cadastre Mariana");
        ResponseStatusException noQuotaEx = assertThrows(ResponseStatusException.class,
            () -> assistantCtrl.extractCustomer(authentication(orgA.subject()), orgA.slug(), req));
        assertEquals(403, noQuotaEx.getStatusCode().value());

        // 2. Upgrade da Org A para plano com 2 chamadas de IA para teste
        UUID customPlanId = UUID.randomUUID();
        String aiPlanCode = "AI_PLAN_" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        jdbc.update("""
            INSERT INTO saas_plans (id, code, version, display_name, description, price_amount, currency, billing_interval, entitlements, active)
            VALUES (?, ?, 1, 'Plan with AI', 'Quota testing', 100, 'BRL', 'MONTHLY',
                    '{"core":true,"teamSeats":10,"units":5,"aiMonthlyAllowance":2}'::jsonb, TRUE)
            """, customPlanId, aiPlanCode);
        jdbc.update("INSERT INTO saas_subscriptions (id, tenant_id, plan_id, status) VALUES (?, ?, ?, 'ACTIVE')",
            UUID.randomUUID(), orgA.id(), customPlanId);

        // Primeira chamada dentro da cota -> Sucesso
        var res1 = assistantCtrl.extractCustomer(authentication(orgA.subject()), orgA.slug(), req);
        assertEquals("SUCCESS", res1.status());

        // Segunda chamada dentro da cota -> Sucesso
        var res2 = assistantCtrl.extractCustomer(authentication(orgA.subject()), orgA.slug(), req);
        assertEquals("SUCCESS", res2.status());

        // Terceira chamada (cota esgotada) -> 429 Too Many Requests
        ResponseStatusException quotaEx = assertThrows(ResponseStatusException.class,
            () -> assistantCtrl.extractCustomer(authentication(orgA.subject()), orgA.slug(), req));
        assertEquals(429, quotaEx.getStatusCode().value());

        // 3. A Org B permanece independente e seu acesso é avaliado exclusivamente pelo seu próprio plano
        assertThrows(ResponseStatusException.class,
            () -> assistantCtrl.extractCustomer(authentication(orgB.subject()), orgB.slug(), req));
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

    private String createMember(TenantContext tenant, String role) {
        UUID userId = UUID.randomUUID();
        UUID membershipId = UUID.randomUUID();
        String subject = "subject-" + userId;
        jdbc.update("INSERT INTO users (id, email, display_name, identity_issuer, external_subject) VALUES (?, ?, ?, ?, ?)",
            userId, userId + "@integration.test", "Member user", ISSUER, subject);
        jdbc.update("INSERT INTO tenant_memberships (id, tenant_id, user_id, role, status) VALUES (?, ?, ?, ?, 'ACTIVE')",
            membershipId, tenant.id(), userId, role);
        return subject;
    }

    private static JwtAuthenticationToken authentication(String subject) {
        Jwt token = Jwt.withTokenValue("integration-token-" + subject)
            .header("alg", "none")
            .issuer(ISSUER)
            .subject(subject)
            .build();
        return new JwtAuthenticationToken(token);
    }

    private record TenantContext(UUID id, String slug, String subject) {}
}
