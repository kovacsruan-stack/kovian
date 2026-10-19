package com.kovian.api.admin;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kovian.api.admin.PlatformAdminAuthService.AdminProfileView;
import com.kovian.api.admin.PlatformAdminAuthService.AdminSessionResponse;
import com.kovian.api.admin.PlatformAdminAuthService.AuthenticatedPlatformAdmin;
import com.kovian.api.admin.PlatformAdminAuthService.BootstrapStatusView;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.CurrentSecurityContext;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Global KOVIAN SaaS control plane for PLATFORM_ADMIN operators.
 * Strictly separated from tenant-level controllers and memberships.
 */
@RestController
@RequestMapping("/api/admin")
public class PlatformAdminController {
    private static final Set<String> TENANT_STATUSES = Set.of("ACTIVE", "SUSPENDED", "CLOSED");
    private static final Set<String> ADMIN_STATUSES = Set.of("ACTIVE", "SUSPENDED", "REVOKED");

    private final JdbcTemplate jdbc;
    private final PlatformAdminAuthService authService;
    private final ObjectMapper objectMapper;
    private final boolean oidcConfigured;
    private final boolean corsConfigured;
    private final boolean stripeConfigured;
    private final boolean apiDocsEnabled;
    private final boolean trustProxyHeaders;

    public PlatformAdminController(
            JdbcTemplate jdbc,
            PlatformAdminAuthService authService,
            ObjectMapper objectMapper,
            @Value("${kovian.security.issuer-uri:}") String issuerUri,
            @Value("${kovian.security.cors.allowed-origins:}") String corsOrigins,
            @Value("${kovian.billing.stripe.secret-key:}") String stripeSecretKey,
            @Value("${kovian.api-docs.enabled:false}") boolean apiDocsEnabled,
            @Value("${kovian.public-region.trust-proxy-headers:false}") boolean trustProxyHeaders
    ) {
        this.jdbc = jdbc;
        this.authService = authService;
        this.objectMapper = objectMapper;
        this.oidcConfigured = StringUtils.hasText(issuerUri);
        this.corsConfigured = StringUtils.hasText(corsOrigins);
        this.stripeConfigured = StringUtils.hasText(stripeSecretKey);
        this.apiDocsEnabled = apiDocsEnabled;
        this.trustProxyHeaders = trustProxyHeaders;
    }

    @GetMapping({"/auth/status", "/auth/bootstrap-status"})
    public BootstrapStatusView bootstrapStatus() {
        return authService.getBootstrapStatus();
    }

    @PostMapping("/auth/bootstrap")
    @ResponseStatus(HttpStatus.CREATED)
    public AdminSessionResponse bootstrap(
            @Valid @RequestBody BootstrapAdminRequest request,
            HttpServletRequest servletRequest
    ) {
        return authService.bootstrapFirstAdmin(
            request.bootstrapToken(),
            request.email(),
            request.displayName(),
            request.password(),
            servletRequest.getRemoteAddr(),
            servletRequest.getHeader("User-Agent")
        );
    }

    @PostMapping("/auth/login")
    public AdminSessionResponse login(
            @Valid @RequestBody AdminLoginRequest request,
            HttpServletRequest servletRequest
    ) {
        return authService.login(
            request.email(),
            request.password(),
            servletRequest.getRemoteAddr(),
            servletRequest.getHeader("User-Agent")
        );
    }

    @PostMapping("/auth/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(
            @CurrentSecurityContext(expression = "authentication") Authentication authentication,
            HttpServletRequest servletRequest
    ) {
        String rawToken = PlatformAdminAuthenticationFilter.extractAdminToken(servletRequest);
        AuthenticatedPlatformAdmin actor = null;
        try {
            actor = authService.requireActiveAdmin(authentication);
        } catch (RuntimeException ignored) {
            // Logout remains idempotent even if the session already expired.
        }
        authService.logout(rawToken, actor);
    }

    @GetMapping("/auth/me")
    public AdminSessionStatusView me(
            @CurrentSecurityContext(expression = "authentication") Authentication authentication
    ) {
        AuthenticatedPlatformAdmin admin = authService.requireActiveAdmin(authentication);
        return new AdminSessionStatusView(
            new AdminProfileView(
                admin.adminId(),
                admin.email(),
                admin.displayName(),
                admin.role(),
                "ACTIVE",
                admin.lastLoginAt() == null ? null : admin.lastLoginAt().toString()
            ),
            admin.expiresAt() == null ? null : admin.expiresAt().toString()
        );
    }

    @PostMapping("/auth/change-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(
            @CurrentSecurityContext(expression = "authentication") Authentication authentication,
            @Valid @RequestBody ChangePasswordRequest request
    ) {
        AuthenticatedPlatformAdmin admin = authService.requireActiveAdmin(authentication);
        authService.changePassword(admin, request.currentPassword(), request.newPassword());
    }

    @GetMapping("/overview")
    public PlatformOverviewView overview(
            @CurrentSecurityContext(expression = "authentication") Authentication authentication
    ) {
        authService.requireActiveAdmin(authentication);

        int totalTenants = count("SELECT count(*) FROM tenants");
        int activeTenants = count("SELECT count(*) FROM tenants WHERE status = 'ACTIVE'");
        int suspendedTenants = count("SELECT count(*) FROM tenants WHERE status = 'SUSPENDED'");
        int closedTenants = count("SELECT count(*) FROM tenants WHERE status = 'CLOSED'");

        int totalUsers = count("SELECT count(*) FROM users");
        int activeUsers = count("SELECT count(*) FROM users WHERE status = 'ACTIVE'");

        int activeSubscriptions = count("SELECT count(*) FROM saas_subscriptions WHERE status = 'ACTIVE'");
        int trialingSubscriptions = count("SELECT count(*) FROM saas_subscriptions WHERE status = 'TRIALING'");
        int pastDueSubscriptions = count("SELECT count(*) FROM saas_subscriptions WHERE status = 'PAST_DUE'");
        int stripeConnectedTenants = count(
            "SELECT count(*) FROM tenant_billing_accounts WHERE subscription_status IN ('active', 'trialing')"
        );

        int totalPlans = count("SELECT count(*) FROM saas_plans");
        int activePlans = count("SELECT count(*) FROM saas_plans WHERE active = TRUE");
        int totalBookings = count("SELECT count(*) FROM bookings");
        int totalCustomers = count("SELECT count(*) FROM customers");
        int platformAdmins = count("SELECT count(*) FROM platform_admins WHERE status = 'ACTIVE'");

        List<CurrencyFinancialSummary> invoiceTotals = jdbc.query("""
            SELECT currency,
                   count(*) FILTER (WHERE status = 'PAID') AS paid_invoices,
                   COALESCE(sum(amount) FILTER (WHERE status = 'PAID'), 0) AS paid_amount,
                   count(*) FILTER (WHERE status = 'OPEN') AS open_invoices,
                   COALESCE(sum(amount) FILTER (WHERE status = 'OPEN'), 0) AS open_amount
              FROM saas_invoices
             GROUP BY currency
             ORDER BY currency
            """, (rs, row) -> new CurrencyFinancialSummary(
                rs.getString("currency") == null ? "" : rs.getString("currency").trim(),
                rs.getInt("paid_invoices"),
                rs.getBigDecimal("paid_amount"),
                rs.getInt("open_invoices"),
                rs.getBigDecimal("open_amount")
            ));

        return new PlatformOverviewView(
            totalTenants,
            activeTenants,
            suspendedTenants,
            closedTenants,
            totalUsers,
            activeUsers,
            activeSubscriptions,
            trialingSubscriptions,
            pastDueSubscriptions,
            stripeConnectedTenants,
            totalPlans,
            activePlans,
            totalCustomers,
            totalBookings,
            platformAdmins,
            invoiceTotals
        );
    }

    @GetMapping("/tenants")
    public List<PlatformTenantSummaryView> listTenants(
            @CurrentSecurityContext(expression = "authentication") Authentication authentication,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "50") int limit,
            @RequestParam(defaultValue = "0") int offset
    ) {
        authService.requireActiveAdmin(authentication);
        if (limit < 1 || limit > 200 || offset < 0 || offset > 10000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "limit must be 1..200 and offset must be 0..10000");
        }

        StringBuilder sql = new StringBuilder("""
            SELECT t.id, t.slug, t.display_name, t.status, t.created_at, t.updated_at,
                   COALESCE(bp.business_type, 'GENERAL') AS business_type,
                   COALESCE(tz.timezone_id, bp.timezone, 'America/Sao_Paulo') AS timezone_id,
                   (SELECT count(*) FROM tenant_memberships m WHERE m.tenant_id = t.id AND m.status = 'ACTIVE') AS active_members,
                   (SELECT count(*) FROM customers c WHERE c.tenant_id = t.id) AS total_customers,
                   (SELECT count(*) FROM bookings b WHERE b.tenant_id = t.id) AS total_bookings,
                   COALESCE(tba.plan_code, sp.code, 'FREE') AS plan_code,
                   COALESCE(tba.subscription_status, ss.status, 'NONE') AS subscription_status,
                   COALESCE(
                       CASE WHEN tba.stripe_subscription_id IS NOT NULL THEN 'STRIPE' ELSE NULL END,
                       ss.billing_provider,
                       'NONE'
                   ) AS billing_provider,
                   COALESCE(tba.currency, sp.currency, 'BRL') AS billing_currency,
                   COALESCE(tba.billing_interval, sp.billing_interval, 'MONTHLY') AS billing_interval
              FROM tenants t
              LEFT JOIN tenant_business_profiles bp ON bp.tenant_id = t.id
              LEFT JOIN tenant_timezone_settings tz ON tz.tenant_id = t.id
              LEFT JOIN tenant_billing_accounts tba ON tba.tenant_id = t.id
              LEFT JOIN saas_subscriptions ss ON ss.tenant_id = t.id AND ss.status <> 'CANCELLED'
              LEFT JOIN saas_plans sp ON sp.id = ss.plan_id
             WHERE 1 = 1
            """);

        List<Object> params = new ArrayList<>();
        if (StringUtils.hasText(status)) {
            String normalizedStatus = status.trim().toUpperCase(Locale.ROOT);
            if (!TENANT_STATUSES.contains(normalizedStatus)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid tenant status filter.");
            }
            sql.append(" AND t.status = ?");
            params.add(normalizedStatus);
        }
        if (StringUtils.hasText(search)) {
            String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
            sql.append(" AND (lower(t.slug) LIKE ? OR lower(t.display_name) LIKE ?)");
            params.add(pattern);
            params.add(pattern);
        }
        sql.append(" ORDER BY t.created_at DESC, t.slug ASC LIMIT ? OFFSET ?");
        params.add(limit);
        params.add(offset);

        return jdbc.query(sql.toString(), (rs, row) -> new PlatformTenantSummaryView(
            rs.getObject("id", UUID.class),
            rs.getString("slug"),
            rs.getString("display_name"),
            rs.getString("status"),
            rs.getString("business_type"),
            rs.getString("timezone_id"),
            rs.getInt("active_members"),
            rs.getInt("total_customers"),
            rs.getInt("total_bookings"),
            rs.getString("plan_code") == null ? "FREE" : rs.getString("plan_code").trim(),
            rs.getString("subscription_status"),
            rs.getString("billing_provider"),
            rs.getString("billing_currency") == null ? "BRL" : rs.getString("billing_currency").trim(),
            rs.getString("billing_interval"),
            rs.getObject("created_at", OffsetDateTime.class),
            rs.getObject("updated_at", OffsetDateTime.class)
        ), params.toArray());
    }

    @PatchMapping("/tenants/{tenantId}/status")
    @Transactional
    public PlatformTenantStatusUpdatedView updateTenantStatus(
            @CurrentSecurityContext(expression = "authentication") Authentication authentication,
            @PathVariable UUID tenantId,
            @Valid @RequestBody UpdateTenantStatusRequest request
    ) {
        AuthenticatedPlatformAdmin actor = authService.requireActiveAdmin(authentication);
        String nextStatus = request.status().trim().toUpperCase(Locale.ROOT);
        if (!TENANT_STATUSES.contains(nextStatus)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "status must be ACTIVE, SUSPENDED or CLOSED");
        }
        String reason = request.reason().trim();
        if (reason.length() < 3 || reason.length() > 240) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "reason must be between 3 and 240 characters");
        }

        List<Map<String, Object>> current = jdbc.queryForList(
            "SELECT slug, status FROM tenants WHERE id = ? FOR UPDATE",
            tenantId
        );
        if (current.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Tenant not found.");
        }
        String slug = String.valueOf(current.get(0).get("slug"));
        String previousStatus = String.valueOf(current.get(0).get("status"));

        jdbc.update("UPDATE tenants SET status = ?, updated_at = now() WHERE id = ?", nextStatus, tenantId);
        authService.recordAudit(
            actor.adminId(),
            actor.email(),
            "PLATFORM_TENANT_STATUS_UPDATED",
            "TENANT",
            tenantId.toString(),
            Map.of(
                "tenantSlug", slug,
                "previousStatus", previousStatus,
                "newStatus", nextStatus,
                "reason", reason
            )
        );
        return new PlatformTenantStatusUpdatedView(tenantId, slug, previousStatus, nextStatus, OffsetDateTime.now());
    }

    @PostMapping("/tenants/{tenantId}/plan")
    @Transactional
    public PlatformTenantPlanAssignedView assignTenantPlan(
            @CurrentSecurityContext(expression = "authentication") Authentication authentication,
            @PathVariable UUID tenantId,
            @Valid @RequestBody AssignTenantPlanRequest request
    ) {
        AuthenticatedPlatformAdmin actor = authService.requireActiveAdmin(authentication);
        String targetPlanCode = request.planCode().trim().toUpperCase(Locale.ROOT);
        if (!Set.of("FREE", "STARTER", "PRO", "BUSINESS").contains(targetPlanCode)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "planCode must be FREE, STARTER, PRO or BUSINESS");
        }
        String reason = request.reason().trim();
        if (reason.length() < 3 || reason.length() > 240) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "reason must be between 3 and 240 characters");
        }

        List<Map<String, Object>> tenantRows = jdbc.queryForList(
            "SELECT slug FROM tenants WHERE id = ? FOR UPDATE",
            tenantId
        );
        if (tenantRows.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Tenant not found.");
        }
        String tenantSlug = String.valueOf(tenantRows.get(0).get("slug"));

        List<Map<String, Object>> planRows = jdbc.queryForList("""
            SELECT id, code, currency, billing_interval
              FROM saas_plans
             WHERE code = ?
             ORDER BY version DESC
             LIMIT 1
            """, targetPlanCode);
        if (planRows.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "SaaS plan not found for code: " + targetPlanCode);
        }
        UUID planId = (UUID) planRows.get(0).get("id");
        String currency = planRows.get(0).get("currency") == null
            ? "BRL" : String.valueOf(planRows.get(0).get("currency")).trim();

        jdbc.update("""
            UPDATE saas_subscriptions
               SET status = 'CANCELLED', cancelled_at = now(), updated_at = now()
             WHERE tenant_id = ? AND status <> 'CANCELLED'
            """, tenantId);

        UUID subscriptionId = UUID.randomUUID();
        jdbc.update("""
            INSERT INTO saas_subscriptions
                (id, tenant_id, plan_id, status, billing_provider, current_period_start, current_period_end, cancel_at_period_end)
            VALUES (?, ?, ?, 'ACTIVE', 'MANUAL', now(), now() + interval '1 year', FALSE)
            """, subscriptionId, tenantId, planId);

        if ("FREE".equals(targetPlanCode)) {
            jdbc.update("DELETE FROM tenant_billing_accounts WHERE tenant_id = ? AND stripe_subscription_id IS NULL", tenantId);
        } else {
            jdbc.update("""
                INSERT INTO tenant_billing_accounts
                    (tenant_id, plan_code, currency, billing_interval, subscription_status, current_period_end, cancel_at_period_end, updated_at)
                VALUES (?, ?, ?, 'month', 'active', now() + interval '1 year', FALSE, now())
                ON CONFLICT (tenant_id) DO UPDATE SET
                    plan_code = EXCLUDED.plan_code,
                    subscription_status = 'active',
                    current_period_end = EXCLUDED.current_period_end,
                    cancel_at_period_end = FALSE,
                    updated_at = now()
                """, tenantId, targetPlanCode, currency);
        }

        authService.recordAudit(
            actor.adminId(),
            actor.email(),
            "PLATFORM_TENANT_PLAN_ASSIGNED",
            "TENANT",
            tenantId.toString(),
            Map.of(
                "tenantSlug", tenantSlug,
                "planCode", targetPlanCode,
                "subscriptionId", subscriptionId.toString(),
                "reason", reason
            )
        );
        return new PlatformTenantPlanAssignedView(
            tenantId,
            tenantSlug,
            targetPlanCode,
            "ACTIVE",
            "MANUAL",
            OffsetDateTime.now()
        );
    }

    @GetMapping("/plans")
    public List<PlatformPlanView> listPlans(
            @CurrentSecurityContext(expression = "authentication") Authentication authentication
    ) {
        authService.requireActiveAdmin(authentication);
        return jdbc.query("""
            SELECT p.id, p.code, p.version, p.display_name, p.description, p.price_amount,
                   p.currency, p.billing_interval, p.entitlements::text AS entitlements_json,
                   p.active, p.created_at,
                   (SELECT count(*) FROM saas_subscriptions s WHERE s.plan_id = p.id AND s.status <> 'CANCELLED') AS active_subscribers
              FROM saas_plans p
             ORDER BY p.price_amount ASC, p.code ASC, p.version DESC
            """, (rs, row) -> new PlatformPlanView(
                rs.getObject("id", UUID.class),
                rs.getString("code"),
                rs.getInt("version"),
                rs.getString("display_name"),
                rs.getString("description"),
                rs.getBigDecimal("price_amount"),
                rs.getString("currency") == null ? "" : rs.getString("currency").trim(),
                rs.getString("billing_interval"),
                rs.getString("entitlements_json"),
                rs.getBoolean("active"),
                rs.getInt("active_subscribers"),
                rs.getObject("created_at", OffsetDateTime.class)
            ));
    }

    @PatchMapping("/plans/{planId}/status")
    @Transactional
    public PlatformPlanView updatePlanStatus(
            @CurrentSecurityContext(expression = "authentication") Authentication authentication,
            @PathVariable UUID planId,
            @Valid @RequestBody UpdatePlanStatusRequest request
    ) {
        AuthenticatedPlatformAdmin actor = authService.requireActiveAdmin(authentication);
        int updated = jdbc.update("UPDATE saas_plans SET active = ? WHERE id = ?", request.active(), planId);
        if (updated == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "SaaS plan not found.");
        }
        authService.recordAudit(
            actor.adminId(),
            actor.email(),
            "PLATFORM_SAAS_PLAN_STATUS_UPDATED",
            "SAAS_PLAN",
            planId.toString(),
            Map.of("active", request.active())
        );
        return listPlans(authentication).stream()
            .filter(plan -> plan.id().equals(planId))
            .findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "SaaS plan not found."));
    }

    public List<PlatformSubscriptionView> listSubscriptions(
            Authentication authentication,
            int limit,
            int offset
    ) {
        return listSubscriptions(authentication, null, null, null, limit, offset);
    }

    @GetMapping("/subscriptions")
    public List<PlatformSubscriptionView> listSubscriptions(
            @CurrentSecurityContext(expression = "authentication") Authentication authentication,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String provider,
            @RequestParam(defaultValue = "50") int limit,
            @RequestParam(defaultValue = "0") int offset
    ) {
        authService.requireActiveAdmin(authentication);
        if (limit < 1 || limit > 200 || offset < 0 || offset > 10000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "limit must be 1..200 and offset must be 0..10000");
        }
        StringBuilder sql = new StringBuilder("""
            SELECT s.id, s.tenant_id, t.slug AS tenant_slug, t.display_name AS tenant_name,
                   p.code AS plan_code, p.display_name AS plan_name,
                   COALESCE(tba.currency, p.currency) AS currency,
                   COALESCE(tba.billing_interval, p.billing_interval) AS billing_interval,
                   s.status,
                   COALESCE(s.billing_provider, CASE WHEN tba.stripe_subscription_id IS NOT NULL THEN 'STRIPE' ELSE 'MANUAL' END) AS billing_provider,
                   COALESCE(tba.current_period_end, s.current_period_end) AS current_period_end,
                   COALESCE(tba.cancel_at_period_end, s.cancel_at_period_end) AS cancel_at_period_end,
                   s.updated_at
              FROM saas_subscriptions s
              JOIN tenants t ON t.id = s.tenant_id
              JOIN saas_plans p ON p.id = s.plan_id
              LEFT JOIN tenant_billing_accounts tba ON tba.tenant_id = s.tenant_id
             WHERE 1 = 1
            """);
        List<Object> params = new ArrayList<>();
        if (StringUtils.hasText(status)) {
            sql.append(" AND upper(s.status) = ?");
            params.add(status.trim().toUpperCase(Locale.ROOT));
        }
        if (StringUtils.hasText(provider)) {
            sql.append(" AND upper(COALESCE(s.billing_provider, CASE WHEN tba.stripe_subscription_id IS NOT NULL THEN 'STRIPE' ELSE 'MANUAL' END)) = ?");
            params.add(provider.trim().toUpperCase(Locale.ROOT));
        }
        if (StringUtils.hasText(search)) {
            String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
            sql.append(" AND (lower(t.slug) LIKE ? OR lower(t.display_name) LIKE ? OR lower(p.code) LIKE ?)");
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }
        sql.append(" ORDER BY s.updated_at DESC, s.created_at DESC LIMIT ? OFFSET ?");
        params.add(limit);
        params.add(offset);

        return jdbc.query(sql.toString(), (rs, row) -> new PlatformSubscriptionView(
                rs.getObject("id", UUID.class),
                rs.getObject("tenant_id", UUID.class),
                rs.getString("tenant_slug"),
                rs.getString("tenant_name"),
                rs.getString("plan_code"),
                rs.getString("plan_name"),
                rs.getString("currency") == null ? "BRL" : rs.getString("currency").trim(),
                rs.getString("billing_interval"),
                rs.getString("status"),
                rs.getString("billing_provider"),
                rs.getObject("current_period_end", OffsetDateTime.class),
                rs.getBoolean("cancel_at_period_end"),
                rs.getObject("updated_at", OffsetDateTime.class)
            ), params.toArray());
    }

    @GetMapping("/users")
    public List<PlatformAdminUserView> listAdminUsers(
            @CurrentSecurityContext(expression = "authentication") Authentication authentication
    ) {
        authService.requireActiveAdmin(authentication);
        return jdbc.query("""
            SELECT id, email, display_name, role, status, last_login_at, created_at, updated_at
              FROM platform_admins
             ORDER BY created_at ASC, email ASC
            """, (rs, row) -> new PlatformAdminUserView(
                rs.getObject("id", UUID.class),
                rs.getString("email"),
                rs.getString("display_name"),
                rs.getString("role"),
                rs.getString("status"),
                rs.getObject("last_login_at", OffsetDateTime.class),
                rs.getObject("created_at", OffsetDateTime.class),
                rs.getObject("updated_at", OffsetDateTime.class)
            ));
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public PlatformAdminUserView createAdminUser(
            @CurrentSecurityContext(expression = "authentication") Authentication authentication,
            @Valid @RequestBody CreatePlatformAdminRequest request
    ) {
        AuthenticatedPlatformAdmin actor = authService.requireActiveAdmin(authentication);
        String email = PlatformAdminAuthService.normalizeEmail(request.email());
        String displayName = PlatformAdminAuthService.normalizeDisplayName(request.displayName());
        String passwordHash = authService.encodeValidatedPassword(request.password());
        UUID adminId = UUID.randomUUID();
        try {
            jdbc.update("""
                INSERT INTO platform_admins (id, email, display_name, password_hash, role, status, created_by_admin_id)
                VALUES (?, ?, ?, ?, 'PLATFORM_ADMIN', 'ACTIVE', ?)
                """, adminId, email, displayName, passwordHash, actor.adminId());
        } catch (DuplicateKeyException duplicate) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An administrator with this email already exists.");
        }
        authService.recordAudit(
            actor.adminId(),
            actor.email(),
            "PLATFORM_ADMIN_USER_CREATED",
            "PLATFORM_ADMIN",
            adminId.toString(),
            Map.of("createdEmail", email)
        );
        return new PlatformAdminUserView(
            adminId, email, displayName, PlatformAdminAuthService.ROLE_PLATFORM_ADMIN, "ACTIVE", null, OffsetDateTime.now(), OffsetDateTime.now()
        );
    }

    @PatchMapping("/users/{adminId}/status")
    @Transactional
    public PlatformAdminUserView updateAdminUserStatus(
            @CurrentSecurityContext(expression = "authentication") Authentication authentication,
            @PathVariable UUID adminId,
            @Valid @RequestBody UpdatePlatformAdminStatusRequest request
    ) {
        AuthenticatedPlatformAdmin actor = authService.requireActiveAdmin(authentication);
        String nextStatus = request.status().trim().toUpperCase(Locale.ROOT);
        if (!ADMIN_STATUSES.contains(nextStatus)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "status must be ACTIVE, SUSPENDED or REVOKED");
        }
        if (actor.adminId().equals(adminId) && !"ACTIVE".equals(nextStatus)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "You cannot suspend or revoke your own active platform administrator account.");
        }

        List<UUID> activeAdminIds = jdbc.query(
            "SELECT id FROM platform_admins WHERE status = 'ACTIVE' ORDER BY id FOR UPDATE",
            (rs, row) -> rs.getObject("id", UUID.class)
        );
        if (!"ACTIVE".equals(nextStatus) && activeAdminIds.contains(adminId) && activeAdminIds.size() <= 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "At least one active PLATFORM_ADMIN must remain on the platform.");
        }

        int updated = jdbc.update(
            "UPDATE platform_admins SET status = ?, updated_at = now() WHERE id = ?",
            nextStatus, adminId
        );
        if (updated == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Platform administrator not found.");
        }
        if (!"ACTIVE".equals(nextStatus)) {
            jdbc.update(
                "UPDATE platform_admin_sessions SET revoked_at = now() WHERE admin_id = ? AND revoked_at IS NULL",
                adminId
            );
        }
        authService.recordAudit(
            actor.adminId(),
            actor.email(),
            "PLATFORM_ADMIN_USER_STATUS_UPDATED",
            "PLATFORM_ADMIN",
            adminId.toString(),
            Map.of("newStatus", nextStatus)
        );
        return listAdminUsers(authentication).stream()
            .filter(user -> user.id().equals(adminId))
            .findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Platform administrator not found."));
    }

    public List<PlatformAuditEventView> listAuditEvents(
            Authentication authentication,
            String action,
            int limit,
            int offset
    ) {
        return listAuditEvents(authentication, action, null, null, null, null, limit, offset);
    }

    @GetMapping("/audit-events")
    public List<PlatformAuditEventView> listAuditEvents(
            @CurrentSecurityContext(expression = "authentication") Authentication authentication,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String actor,
            @RequestParam(required = false) String resourceType,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestParam(defaultValue = "50") int limit,
            @RequestParam(defaultValue = "0") int offset
    ) {
        authService.requireActiveAdmin(authentication);
        if (limit < 1 || limit > 200 || offset < 0 || offset > 10000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "limit must be 1..200 and offset must be 0..10000");
        }
        StringBuilder sql = new StringBuilder("""
            SELECT id, actor_admin_id, actor_email, action, resource_type, resource_id,
                   metadata::text AS metadata_json, occurred_at
              FROM platform_audit_events
             WHERE 1 = 1
            """);
        List<Object> params = new ArrayList<>();
        if (StringUtils.hasText(action)) {
            sql.append(" AND action LIKE ?");
            params.add("%" + action.trim().toUpperCase(Locale.ROOT) + "%");
        }
        if (StringUtils.hasText(actor)) {
            sql.append(" AND lower(COALESCE(actor_email, '')) LIKE ?");
            params.add("%" + actor.trim().toLowerCase(Locale.ROOT) + "%");
        }
        if (StringUtils.hasText(resourceType)) {
            sql.append(" AND upper(COALESCE(resource_type, '')) = ?");
            params.add(resourceType.trim().toUpperCase(Locale.ROOT));
        }
        if (StringUtils.hasText(from)) {
            try {
                OffsetDateTime fromTime = OffsetDateTime.parse(from.trim());
                sql.append(" AND occurred_at >= ?");
                params.add(fromTime);
            } catch (RuntimeException ignored) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid ISO-8601 'from' timestamp.");
            }
        }
        if (StringUtils.hasText(to)) {
            try {
                OffsetDateTime toTime = OffsetDateTime.parse(to.trim());
                sql.append(" AND occurred_at <= ?");
                params.add(toTime);
            } catch (RuntimeException ignored) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid ISO-8601 'to' timestamp.");
            }
        }
        sql.append(" ORDER BY occurred_at DESC, id DESC LIMIT ? OFFSET ?");
        params.add(limit);
        params.add(offset);

        return jdbc.query(sql.toString(), (rs, row) -> new PlatformAuditEventView(
            rs.getObject("id", UUID.class),
            rs.getObject("actor_admin_id", UUID.class),
            rs.getString("actor_email"),
            rs.getString("action"),
            rs.getString("resource_type"),
            rs.getString("resource_id"),
            rs.getString("metadata_json"),
            rs.getObject("occurred_at", OffsetDateTime.class)
        ), params.toArray());
    }

    @GetMapping("/settings")
    public PlatformSettingsPayload getSettings(
            @CurrentSecurityContext(expression = "authentication") Authentication authentication
    ) {
        authService.requireActiveAdmin(authentication);
        List<PlatformSettingItem> settings = jdbc.query("""
            SELECT setting_key, setting_value::text AS value_json, description, updated_by_admin_id, updated_at
              FROM platform_settings
             ORDER BY setting_key ASC
            """, (rs, row) -> new PlatformSettingItem(
                rs.getString("setting_key"),
                rs.getString("value_json"),
                rs.getString("description"),
                rs.getObject("updated_by_admin_id", UUID.class),
                rs.getObject("updated_at", OffsetDateTime.class)
            ));

        PlatformRuntimeStatus runtime = new PlatformRuntimeStatus(
            oidcConfigured,
            corsConfigured,
            stripeConfigured,
            apiDocsEnabled,
            trustProxyHeaders,
            List.of("BRL", "EUR", "USD")
        );
        return new PlatformSettingsPayload(settings, runtime);
    }

    @PutMapping("/settings/{settingKey}")
    @Transactional
    public PlatformSettingItem updateSetting(
            @CurrentSecurityContext(expression = "authentication") Authentication authentication,
            @PathVariable String settingKey,
            @Valid @RequestBody UpdatePlatformSettingRequest request
    ) {
        AuthenticatedPlatformAdmin actor = authService.requireActiveAdmin(authentication);
        String normalizedKey = settingKey == null ? "" : settingKey.trim().toLowerCase(Locale.ROOT);
        if (!normalizedKey.matches("^[a-z0-9._-]{2,80}$")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid platform setting key.");
        }
        String jsonValue;
        try {
            jsonValue = objectMapper.writeValueAsString(request.value());
        } catch (JsonProcessingException error) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid JSON setting value.");
        }
        String description = request.description() == null ? "" : request.description().trim();

        jdbc.update("""
            INSERT INTO platform_settings (setting_key, setting_value, description, updated_by_admin_id, updated_at)
            VALUES (?, CAST(? AS jsonb), ?, ?, now())
            ON CONFLICT (setting_key) DO UPDATE SET
                setting_value = EXCLUDED.setting_value,
                description = CASE WHEN EXCLUDED.description = '' THEN platform_settings.description ELSE EXCLUDED.description END,
                updated_by_admin_id = EXCLUDED.updated_by_admin_id,
                updated_at = now()
            """, normalizedKey, jsonValue, description, actor.adminId());

        authService.recordAudit(
            actor.adminId(),
            actor.email(),
            "PLATFORM_SETTING_UPDATED",
            "PLATFORM_SETTING",
            normalizedKey,
            Map.of("key", normalizedKey, "value", jsonValue)
        );

        return new PlatformSettingItem(normalizedKey, jsonValue, description, actor.adminId(), OffsetDateTime.now());
    }

    private int count(String sql) {
        Integer value = jdbc.queryForObject(sql, Integer.class);
        return value == null ? 0 : value;
    }

    public record BootstrapAdminRequest(
        @NotBlank @Size(min = 16, max = 256) String bootstrapToken,
        @NotBlank @Email @Size(max = 320) String email,
        @NotBlank @Size(min = 2, max = 180) String displayName,
        @NotBlank @Size(min = 12, max = 128) String password
    ) {}

    public record AdminLoginRequest(
        @NotBlank @Email @Size(max = 320) String email,
        @NotBlank @Size(max = 200) String password
    ) {}

    public record ChangePasswordRequest(
        @NotBlank @Size(max = 200) String currentPassword,
        @NotBlank @Size(min = 12, max = 128) String newPassword
    ) {}

    public record AdminSessionStatusView(AdminProfileView admin, String expiresAt) {}

    public record CurrencyFinancialSummary(
        String currency,
        int paidInvoices,
        BigDecimal paidAmount,
        int openInvoices,
        BigDecimal openAmount
    ) {}

    public record PlatformOverviewView(
        int totalTenants,
        int activeTenants,
        int suspendedTenants,
        int closedTenants,
        int totalUsers,
        int activeUsers,
        int activeSubscriptions,
        int trialingSubscriptions,
        int pastDueSubscriptions,
        int stripeConnectedTenants,
        int totalPlans,
        int activePlans,
        int totalCustomers,
        int totalBookings,
        int activePlatformAdmins,
        List<CurrencyFinancialSummary> invoiceTotals
    ) {}

    public record PlatformTenantSummaryView(
        UUID id,
        String slug,
        String displayName,
        String status,
        String businessType,
        String timezoneId,
        int activeMembers,
        int totalCustomers,
        int totalBookings,
        String planCode,
        String subscriptionStatus,
        String billingProvider,
        String billingCurrency,
        String billingInterval,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
    ) {}

    public record UpdateTenantStatusRequest(
        @NotBlank String status,
        @NotBlank @Size(min = 3, max = 240) String reason
    ) {}

    public record PlatformTenantStatusUpdatedView(
        UUID tenantId,
        String slug,
        String previousStatus,
        String newStatus,
        OffsetDateTime updatedAt
    ) {}

    public record AssignTenantPlanRequest(
        @NotBlank String planCode,
        @NotBlank @Size(min = 3, max = 240) String reason
    ) {}

    public record PlatformTenantPlanAssignedView(
        UUID tenantId,
        String slug,
        String planCode,
        String subscriptionStatus,
        String billingProvider,
        OffsetDateTime updatedAt
    ) {}

    public record PlatformPlanView(
        UUID id,
        String code,
        int version,
        String displayName,
        String description,
        BigDecimal priceAmount,
        String currency,
        String billingInterval,
        String entitlementsJson,
        boolean active,
        int activeSubscribers,
        OffsetDateTime createdAt
    ) {}

    public record UpdatePlanStatusRequest(boolean active) {}

    public record PlatformSubscriptionView(
        UUID id,
        UUID tenantId,
        String tenantSlug,
        String tenantName,
        String planCode,
        String planName,
        String currency,
        String billingInterval,
        String status,
        String billingProvider,
        OffsetDateTime currentPeriodEnd,
        boolean cancelAtPeriodEnd,
        OffsetDateTime updatedAt
    ) {}

    public record PlatformAdminUserView(
        UUID id,
        String email,
        String displayName,
        String role,
        String status,
        OffsetDateTime lastLoginAt,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
    ) {}

    public record CreatePlatformAdminRequest(
        @NotBlank @Email @Size(max = 320) String email,
        @NotBlank @Size(min = 2, max = 180) String displayName,
        @NotBlank @Size(min = 12, max = 128) String password
    ) {}

    public record UpdatePlatformAdminStatusRequest(@NotBlank String status) {}

    public record PlatformAuditEventView(
        UUID id,
        UUID actorAdminId,
        String actorEmail,
        String action,
        String resourceType,
        String resourceId,
        String metadataJson,
        OffsetDateTime occurredAt
    ) {}

    public record PlatformSettingItem(
        String key,
        String valueJson,
        String description,
        UUID updatedByAdminId,
        OffsetDateTime updatedAt
    ) {}

    public record PlatformRuntimeStatus(
        boolean oidcConfigured,
        boolean corsConfigured,
        boolean stripeConfigured,
        boolean apiDocsEnabled,
        boolean trustProxyHeaders,
        List<String> supportedCheckoutCurrencies
    ) {}

    public record PlatformSettingsPayload(
        List<PlatformSettingItem> settings,
        PlatformRuntimeStatus runtime
    ) {}

    public record UpdatePlatformSettingRequest(
        @NotNull Object value,
        @Size(max = 500) String description
    ) {}
}
