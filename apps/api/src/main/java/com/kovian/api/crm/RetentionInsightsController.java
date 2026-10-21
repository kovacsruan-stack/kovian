package com.kovian.api.crm;

import com.kovian.api.tenant.TenantScoped;

import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.CurrentSecurityContext;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Tenant-scoped, explainable retention signals derived only from recorded booking history. */
@RestController
@RequestMapping("/api/tenants/{tenantSlug}/crm/retention")
@TenantScoped
public class RetentionInsightsController {
    private final JdbcTemplate jdbc;
    private final TenantAccessService tenantAccess;

    public RetentionInsightsController(JdbcTemplate jdbc, TenantAccessService tenantAccess) {
        this.jdbc = jdbc;
        this.tenantAccess = tenantAccess;
    }

    @GetMapping
    public RetentionOverview getOverview(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @RequestParam(defaultValue = "60") int inactiveDays,
            @RequestParam(defaultValue = "90") int lookbackDays,
            @RequestParam(defaultValue = "50") int limit) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        if (inactiveDays < 14 || inactiveDays > 365 || lookbackDays < 30 || lookbackDays > 730
                || limit < 1 || limit > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "inactiveDays must be 14..365, lookbackDays 30..730, and limit 1..100");
        }
        OffsetDateTime now = OffsetDateTime.now();
        OffsetDateTime inactiveCutoff = now.minusDays(inactiveDays);
        OffsetDateTime lookbackCutoff = now.minusDays(lookbackDays);
        SummaryRow summary = jdbc.queryForObject("""
            WITH customer_activity AS (
                SELECT c.id, c.status,
                       MAX(b.starts_at) FILTER (WHERE b.status = 'COMPLETED') AS last_completed_at,
                       COUNT(b.id) FILTER (WHERE b.status = 'COMPLETED') AS completed_visits,
                       COUNT(b.id) FILTER (WHERE b.status = 'NO_SHOW' AND b.starts_at >= ?) AS no_shows_in_lookback,
                       MAX(b.starts_at) FILTER (WHERE b.status IN ('PENDING','CONFIRMED','COMPLETED','NO_SHOW')) AS last_booking_at,
                       MIN(b.starts_at) FILTER (WHERE b.status IN ('PENDING','CONFIRMED') AND b.starts_at > now()) AS next_booking_at
                  FROM customers c
                  LEFT JOIN bookings b ON b.tenant_id = c.tenant_id AND b.customer_id = c.id
                 WHERE c.tenant_id = ? AND c.status = 'ACTIVE'
                 GROUP BY c.id, c.status
            )
            SELECT COUNT(*) AS active_customers,
                   COUNT(*) FILTER (WHERE last_completed_at >= ?) AS recently_returned,
                   COUNT(*) FILTER (WHERE completed_visits > 0 AND last_completed_at < ? AND next_booking_at IS NULL) AS at_risk,
                   COUNT(*) FILTER (WHERE completed_visits = 0) AS never_completed,
                   COALESCE(SUM(no_shows_in_lookback), 0) AS no_shows_in_lookback
              FROM customer_activity
            """, (rs, row) -> new SummaryRow(rs.getInt("active_customers"), rs.getInt("recently_returned"),
                rs.getInt("at_risk"), rs.getInt("never_completed"), rs.getInt("no_shows_in_lookback")),
            lookbackCutoff, tenant.tenantId(), lookbackCutoff, inactiveCutoff);
        List<RetentionCandidate> candidates = jdbc.query("""
            SELECT c.id, c.full_name,
                   MAX(b.starts_at) FILTER (WHERE b.status = 'COMPLETED') AS last_completed_at,
                   MIN(b.starts_at) FILTER (WHERE b.status IN ('PENDING','CONFIRMED') AND b.starts_at > now()) AS next_booking_at,
                   COUNT(b.id) FILTER (WHERE b.status = 'COMPLETED') AS completed_visits,
                   COUNT(b.id) FILTER (WHERE b.status = 'NO_SHOW' AND b.starts_at >= ?) AS no_shows_in_lookback,
                   CASE WHEN COUNT(b.id) FILTER (WHERE b.status = 'COMPLETED') = 0
                        THEN 'NO_COMPLETED_VISIT_RECORDED' ELSE 'NO_RECENT_COMPLETED_VISIT' END AS signal
              FROM customers c
              LEFT JOIN bookings b ON b.tenant_id = c.tenant_id AND b.customer_id = c.id
             WHERE c.tenant_id = ? AND c.status = 'ACTIVE'
             GROUP BY c.id, c.full_name
            HAVING COUNT(b.id) FILTER (WHERE b.status = 'COMPLETED') = 0
                OR (MAX(b.starts_at) FILTER (WHERE b.status = 'COMPLETED') < ?
                    AND MIN(b.starts_at) FILTER (WHERE b.status IN ('PENDING','CONFIRMED') AND b.starts_at > now()) IS NULL)
             ORDER BY last_completed_at ASC NULLS FIRST, c.full_name, c.id
             LIMIT ?
            """, (rs, row) -> new RetentionCandidate(rs.getObject("id", UUID.class), rs.getString("full_name"),
                rs.getObject("last_completed_at", OffsetDateTime.class), rs.getObject("next_booking_at", OffsetDateTime.class), rs.getLong("completed_visits"),
                rs.getLong("no_shows_in_lookback"), rs.getString("signal"), inactiveDays, lookbackDays),
            lookbackCutoff, tenant.tenantId(), inactiveCutoff, limit);
        return new RetentionOverview(summary.activeCustomers(), summary.recentlyReturned(), summary.atRisk(),
            summary.neverCompleted(), summary.noShowsInLookback(), inactiveDays, lookbackDays,
            "Signals use completed bookings and recorded no-shows only; absence of a booking is not proof of churn. "
                + "No campaign or customer contact is triggered by this endpoint.", candidates);
    }

    private record SummaryRow(int activeCustomers, int recentlyReturned, int atRisk, int neverCompleted, int noShowsInLookback) {}

    public record RetentionCandidate(UUID customerId, String customerName, OffsetDateTime lastCompletedAt, OffsetDateTime nextBookingAt,
        long completedVisits, long noShowsInLookback, String signal, int inactiveDays, int lookbackDays) {}

    public record RetentionOverview(int activeCustomers, int recentlyReturned, int atRisk,
        int neverCompleted, int noShowsInLookback, int inactiveDays, int lookbackDays,
        String methodology, List<RetentionCandidate> candidates) {}
}
