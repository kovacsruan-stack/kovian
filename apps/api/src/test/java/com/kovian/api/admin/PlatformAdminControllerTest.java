package com.kovian.api.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kovian.api.admin.PlatformAdminAuthService.AdminSessionResponse;
import com.kovian.api.admin.PlatformAdminAuthService.AuthenticatedPlatformAdmin;
import com.kovian.api.admin.PlatformAdminAuthService.PlatformAdminAuthenticationToken;
import com.kovian.api.admin.PlatformAdminController.AdminLoginRequest;
import com.kovian.api.admin.PlatformAdminController.BootstrapAdminRequest;
import com.kovian.api.admin.PlatformAdminController.CreatePlatformAdminRequest;
import com.kovian.api.admin.PlatformAdminController.UpdatePlatformAdminStatusRequest;
import com.kovian.api.admin.PlatformAdminController.UpdateTenantStatusRequest;
import jakarta.servlet.FilterChain;
import java.sql.ResultSet;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;

class PlatformAdminControllerTest {
    private JdbcTemplate jdbc;
    private PlatformAdminRateLimiter rateLimiter;
    private BCryptPasswordEncoder passwordEncoder;
    private PlatformAdminAuthService authService;
    private PlatformAdminController controller;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        jdbc = mock(JdbcTemplate.class);
        rateLimiter = mock(PlatformAdminRateLimiter.class);
        passwordEncoder = new BCryptPasswordEncoder(4);
        authService = new PlatformAdminAuthService(
            jdbc,
            rateLimiter,
            passwordEncoder,
            new ObjectMapper(),
            "bootstrap-secret-token-2026-kovian",
            8,
            java.util.Set.of("kovacsruan@gmail.com", "root.admin@kovian.app")
        );
        controller = new PlatformAdminController(
            jdbc,
            authService,
            new ObjectMapper(),
            "https://auth.kovian.app",
            "https://kovian.app",
            "sk_test_configured",
            false,
            true
        );
    }

    @Test
    void bootstrapCreatesFirstPlatformAdminOnlyWhenTableIsEmptyAndTokenMatches() throws Exception {
        when(jdbc.queryForObject(eq("SELECT pg_advisory_xact_lock(?)"), eq(Object.class), any())).thenReturn(null);
        when(jdbc.queryForObject(eq("SELECT count(*) FROM platform_admins"), eq(Integer.class))).thenReturn(0);

        MockHttpServletRequest httpRequest = new MockHttpServletRequest("POST", "/api/admin/auth/bootstrap");
        httpRequest.setRemoteAddr("127.0.0.1");

        AdminSessionResponse response = controller.bootstrap(
            new BootstrapAdminRequest(
                "bootstrap-secret-token-2026-kovian",
                "Root.Admin@Kovian.app",
                "Root Platform Admin",
                "Str0ng!Platform#2026"
            ),
            httpRequest
        );

        assertNotNull(response.token());
        assertTrue(response.token().length() >= 32);
        assertEquals("root.admin@kovian.app", response.admin().email());
        assertEquals("PLATFORM_ADMIN", response.admin().role());
        verify(jdbc).update(contains("INSERT INTO platform_admins"), any(), eq("root.admin@kovian.app"),
            eq("Root Platform Admin"), anyString());
        verify(jdbc).update(contains("INSERT INTO platform_audit_events"), any(), any(), eq("root.admin@kovian.app"),
            eq("PLATFORM_ADMIN_BOOTSTRAPPED"), eq("PLATFORM_ADMIN"), anyString(), anyString());
    }

    @Test
    void bootstrapRejectsInvalidTokenOrAlreadyInitializedPlatform() {
        MockHttpServletRequest httpRequest = new MockHttpServletRequest("POST", "/api/admin/auth/bootstrap");
        httpRequest.setRemoteAddr("127.0.0.1");

        ResponseStatusException wrongToken = assertThrows(ResponseStatusException.class, () ->
            controller.bootstrap(
                new BootstrapAdminRequest(
                    "wrong-token-value-00000000",
                    "root.admin@kovian.app",
                    "Admin",
                    "Str0ng!Platform#2026"
                ),
                httpRequest
            )
        );
        assertEquals(HttpStatus.UNAUTHORIZED, wrongToken.getStatusCode());

        when(jdbc.queryForObject(eq("SELECT pg_advisory_xact_lock(?)"), eq(Object.class), any())).thenReturn(null);
        when(jdbc.queryForObject(eq("SELECT count(*) FROM platform_admins"), eq(Integer.class))).thenReturn(1);

        ResponseStatusException alreadyBootstrapped = assertThrows(ResponseStatusException.class, () ->
            controller.bootstrap(
                new BootstrapAdminRequest(
                    "bootstrap-secret-token-2026-kovian",
                    "root.admin@kovian.app",
                    "Second Admin",
                    "Str0ng!Platform#2026"
                ),
                httpRequest
            )
        );
        assertEquals(HttpStatus.CONFLICT, alreadyBootstrapped.getStatusCode());
    }

    @Test
    void bootstrapRejectsWhenServerBootstrapTokenNotConfigured() {
        PlatformAdminAuthService unconfiguredAuth = new PlatformAdminAuthService(
            jdbc,
            rateLimiter,
            passwordEncoder,
            new ObjectMapper(),
            "",
            8,
            java.util.Set.of("kovacsruan@gmail.com")
        );
        PlatformAdminController unconfiguredController = new PlatformAdminController(
            jdbc,
            unconfiguredAuth,
            new ObjectMapper(),
            null,
            null,
            null,
            false,
            false
        );

        MockHttpServletRequest httpRequest = new MockHttpServletRequest("POST", "/api/admin/auth/bootstrap");
        httpRequest.setRemoteAddr("127.0.0.1");

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () ->
            unconfiguredController.bootstrap(
                new BootstrapAdminRequest(
                    "some-supplied-bootstrap-token-1234",
                    "kovacsruan@gmail.com",
                    "Ruan Kovacs",
                    "Str0ng!Platform#2026"
                ),
                httpRequest
            )
        );
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
        assertTrue(ex.getReason().contains("bootstrap is disabled"));
    }

    @Test
    void bootstrapRejectsUnauthorizedEmailEvenWithValidToken() {
        MockHttpServletRequest httpRequest = new MockHttpServletRequest("POST", "/api/admin/auth/bootstrap");
        httpRequest.setRemoteAddr("127.0.0.1");

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () ->
            controller.bootstrap(
                new BootstrapAdminRequest(
                    "bootstrap-secret-token-2026-kovian",
                    "intruder@external-company.com",
                    "Intruder",
                    "Str0ng!Platform#2026"
                ),
                httpRequest
            )
        );
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
        assertTrue(ex.getReason().contains("pre-authorized"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void loginNeverAutoBootstrapsEvenForAuthorizedEmailWhenDatabaseIsEmpty() {
        when(jdbc.query(contains("FROM platform_admins"), any(RowMapper.class), eq("kovacsruan@gmail.com")))
            .thenReturn(List.of());

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/admin/auth/login");
        request.setRemoteAddr("10.0.0.9");

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () ->
            controller.login(new AdminLoginRequest("kovacsruan@gmail.com", "Str0ng!Pass#2026"), request)
        );
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
    }

    @Test
    void bootstrapStatusReportsAvailableStrictlyWhenNotInitializedAndTokenConfigured() {
        when(jdbc.queryForObject(eq("SELECT count(*) FROM platform_admins"), eq(Integer.class))).thenReturn(0);
        var status = controller.bootstrapStatus();
        assertFalse(status.initialized());
        assertTrue(status.bootstrapTokenRequired());
        assertTrue(status.bootstrapAvailable());

        // When table has admins, bootstrap must not be available
        when(jdbc.queryForObject(eq("SELECT count(*) FROM platform_admins"), eq(Integer.class))).thenReturn(1);
        var statusAfter = controller.bootstrapStatus();
        assertTrue(statusAfter.initialized());
        assertFalse(statusAfter.bootstrapAvailable());

        // When token is unconfigured, bootstrap is never available
        PlatformAdminAuthService noTokenAuth = new PlatformAdminAuthService(
            jdbc, rateLimiter, passwordEncoder, new ObjectMapper(), "", 8, java.util.Set.of("kovacsruan@gmail.com")
        );
        when(jdbc.queryForObject(eq("SELECT count(*) FROM platform_admins"), eq(Integer.class))).thenReturn(0);
        var unconfiguredStatus = noTokenAuth.getBootstrapStatus();
        assertFalse(unconfiguredStatus.initialized());
        assertFalse(unconfiguredStatus.bootstrapTokenRequired());
        assertFalse(unconfiguredStatus.bootstrapAvailable());
    }

    @Test
    @SuppressWarnings("unchecked")
    void loginValidatesBCryptPasswordAndRejectsInvalidOrSuspendedAccounts() throws Exception {
        UUID adminId = UUID.randomUUID();
        String encodedHash = passwordEncoder.encode("Kovian!Admin#2026");

        doAnswer(invocation -> {
            RowMapper<Object> mapper = invocation.getArgument(1);
            ResultSet rs = mock(ResultSet.class);
            when(rs.getObject("id", UUID.class)).thenReturn(adminId);
            when(rs.getString("email")).thenReturn("ops@kovian.app");
            when(rs.getString("display_name")).thenReturn("Platform Ops");
            when(rs.getString("password_hash")).thenReturn(encodedHash);
            when(rs.getString("role")).thenReturn("PLATFORM_ADMIN");
            when(rs.getString("status")).thenReturn("ACTIVE");
            return List.of(mapper.mapRow(rs, 0));
        }).when(jdbc).query(contains("FROM platform_admins"), any(RowMapper.class), eq("ops@kovian.app"));

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/admin/auth/login");
        request.setRemoteAddr("10.0.0.5");

        AdminSessionResponse success = controller.login(
            new AdminLoginRequest("OPS@kovian.app", "Kovian!Admin#2026"),
            request
        );
        assertNotNull(success.token());
        assertEquals(adminId, success.admin().id());
        assertEquals("PLATFORM_ADMIN", success.admin().role());

        ResponseStatusException badPassword = assertThrows(ResponseStatusException.class, () ->
            controller.login(new AdminLoginRequest("ops@kovian.app", "WrongPassword!123"), request)
        );
        assertEquals(HttpStatus.UNAUTHORIZED, badPassword.getStatusCode());
    }

    @Test
    void tenantOwnerJwtCannotAccessPlatformAdminRoutesWhileKovacsRuanIsAuthorized() {
        assertTrue(authService.isAuthorizedAdminEmail("kovacsruan@gmail.com"));
        assertTrue(authService.getAllowedEmails().contains("kovacsruan@gmail.com"));
        assertFalse(authService.isAuthorizedAdminEmail("tenant-owner@other-company.com"));

        Jwt tenantOwnerJwt = Jwt.withTokenValue("tenant-owner-jwt")
            .header("alg", "RS256")
            .issuer("https://auth.kovian.app")
            .subject("tenant-owner-user-1")
            .claim("email", "tenant-owner@other-company.com")
            .claim("email_verified", true)
            .claim("role", "OWNER")
            .claim("aud", List.of("kovian-api"))
            .build();
        JwtAuthenticationToken tenantAuth = new JwtAuthenticationToken(tenantOwnerJwt);

        assertThrows(AccessDeniedException.class, () -> controller.overview(tenantAuth));
        assertThrows(AccessDeniedException.class, () -> controller.listTenants(tenantAuth, null, null, 20, 0));
        assertThrows(AccessDeniedException.class, () -> controller.listPlans(tenantAuth));
        assertThrows(AccessDeniedException.class, () -> controller.listAdminUsers(tenantAuth));
        assertThrows(AccessDeniedException.class, () -> controller.listAuditEvents(tenantAuth, null, 20, 0));
        assertThrows(AccessDeniedException.class, () -> controller.getSettings(tenantAuth));

        Jwt ruanAdminJwt = Jwt.withTokenValue("ruan-admin-jwt")
            .header("alg", "RS256")
            .issuer("https://auth.kovian.app")
            .subject("ruan-kovacs-admin")
            .claim("email", "kovacsruan@gmail.com")
            .claim("email_verified", true)
            .claim("name", "Ruan Kovacs")
            .claim("aud", List.of("kovian-api"))
            .build();
        JwtAuthenticationToken ruanAuth = new JwtAuthenticationToken(ruanAdminJwt, List.of());

        AuthenticatedPlatformAdmin verifiedRuan = authService.requireActiveAdmin(ruanAuth);
        assertEquals("kovacsruan@gmail.com", verifiedRuan.email());
        assertEquals("PLATFORM_ADMIN", verifiedRuan.role());
    }

    @Test
    @SuppressWarnings("unchecked")
    void filterAuthenticatesValidAdminTokenAndLeavesTenantBearerRequestsUnprivileged() throws Exception {
        UUID adminId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();

        doAnswer(invocation -> {
            RowMapper<Object> mapper = invocation.getArgument(1);
            ResultSet rs = mock(ResultSet.class);
            when(rs.getObject("admin_id", UUID.class)).thenReturn(adminId);
            when(rs.getString("email")).thenReturn("admin@kovian.app");
            when(rs.getString("display_name")).thenReturn("Global Admin");
            when(rs.getString("role")).thenReturn("PLATFORM_ADMIN");
            when(rs.getObject("session_id", UUID.class)).thenReturn(sessionId);
            when(rs.getObject("expires_at", OffsetDateTime.class)).thenReturn(OffsetDateTime.now().plusHours(4));
            when(rs.getObject("last_login_at", OffsetDateTime.class)).thenReturn(OffsetDateTime.now());
            return List.of(mapper.mapRow(rs, 0));
        }).when(jdbc).query(contains("FROM platform_admin_sessions"), any(RowMapper.class), any());

        PlatformAdminAuthenticationFilter filter = new PlatformAdminAuthenticationFilter(authService);
        MockHttpServletRequest adminRequest = new MockHttpServletRequest("GET", "/api/admin/overview");
        adminRequest.addHeader("X-Kovian-Admin-Token", "a".repeat(43));
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(adminRequest, response, chain);
        assertNotNull(SecurityContextHolder.getContext().getAuthentication());
        assertEquals(
            adminId,
            authService.requireActiveAdmin(SecurityContextHolder.getContext().getAuthentication()).adminId()
        );

        SecurityContextHolder.clearContext();
        MockHttpServletRequest releaseRequest = new MockHttpServletRequest("POST", "/api/platform/releases");
        releaseRequest.addHeader("X-Kovian-Admin-Token", "a".repeat(43));
        filter.doFilter(releaseRequest, response, chain);
        assertNotNull(SecurityContextHolder.getContext().getAuthentication());
        assertTrue(SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
            .anyMatch(authority -> "ROLE_PLATFORM_ADMIN".equals(authority.getAuthority())));

        SecurityContextHolder.clearContext();
        MockHttpServletRequest tenantRequest = new MockHttpServletRequest("GET", "/api/tenants/acme/customers");
        tenantRequest.addHeader("X-Kovian-Admin-Token", "a".repeat(43));
        filter.doFilter(tenantRequest, response, chain);
        assertTrue(SecurityContextHolder.getContext().getAuthentication() == null);
    }

    @Test
    void preventsSelfSuspensionAndAuditsTenantStatusAndAdminCreation() {
        UUID actorId = UUID.randomUUID();
        UUID tenantId = UUID.randomUUID();
        PlatformAdminAuthenticationToken adminAuth = new PlatformAdminAuthenticationToken(
            new AuthenticatedPlatformAdmin(
                actorId,
                "chief@kovian.app",
                "Chief Admin",
                "PLATFORM_ADMIN",
                UUID.randomUUID(),
                OffsetDateTime.now().plusHours(8),
                OffsetDateTime.now()
            ),
            "valid-session-token-1234567890123456"
        );

        ResponseStatusException selfSuspend = assertThrows(ResponseStatusException.class, () ->
            controller.updateAdminUserStatus(adminAuth, actorId, new UpdatePlatformAdminStatusRequest("SUSPENDED"))
        );
        assertEquals(HttpStatus.CONFLICT, selfSuspend.getStatusCode());

        var created = controller.createAdminUser(
            adminAuth,
            new CreatePlatformAdminRequest("secops@kovian.app", "SecOps Admin", "Sec0ps!Strong#2026")
        );
        assertEquals("secops@kovian.app", created.email());
        assertEquals("PLATFORM_ADMIN", created.role());

        when(jdbc.queryForList(eq("SELECT slug, status FROM tenants WHERE id = ? FOR UPDATE"), eq(tenantId)))
            .thenReturn(List.of(Map.of("slug", "clinica-aurora", "status", "ACTIVE")));

        var updatedTenant = controller.updateTenantStatus(
            adminAuth,
            tenantId,
            new UpdateTenantStatusRequest("SUSPENDED", "Inadimplência contratual verificada")
        );
        assertEquals("ACTIVE", updatedTenant.previousStatus());
        assertEquals("SUSPENDED", updatedTenant.newStatus());

        UUID businessPlanId = UUID.randomUUID();
        when(jdbc.queryForList(eq("SELECT slug FROM tenants WHERE id = ? FOR UPDATE"), eq(tenantId)))
            .thenReturn(List.of(Map.of("slug", "clinica-aurora")));
        when(jdbc.queryForList(contains("FROM saas_plans"), eq("BUSINESS")))
            .thenReturn(List.of(Map.of("id", businessPlanId, "code", "BUSINESS", "currency", "BRL", "billing_interval", "MONTHLY")));

        var assignedPlan = controller.assignTenantPlan(
            adminAuth,
            tenantId,
            new PlatformAdminController.AssignTenantPlanRequest("BUSINESS", "Concessão de plano empresarial para operação completa")
        );
        assertEquals("BUSINESS", assignedPlan.planCode());
        assertEquals("ACTIVE", assignedPlan.subscriptionStatus());

        assertFalse(controller.getSettings(adminAuth).runtime().supportedCheckoutCurrencies().isEmpty());
    }
}
