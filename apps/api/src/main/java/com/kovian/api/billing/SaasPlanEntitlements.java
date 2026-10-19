package com.kovian.api.billing;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/**
 * Enforces server-side plan limits. Missing limits remain unenforced only for legacy
 * catalog entries; the current FREE plan has an explicit seat limit in migration V19.
 */
@Component
public class SaasPlanEntitlements {
    private final JdbcTemplate jdbc;

    public SaasPlanEntitlements(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void requireSeatAvailableForInvitation(UUID tenantId) {
        requireSeatAvailable(tenantId, null);
    }

    public void requireSeatAvailableForRedemption(UUID tenantId, UUID invitationId) {
        requireSeatAvailable(tenantId, invitationId);
    }

    public void requireUnitAvailableForResource(UUID tenantId, String requestedUnitName) {
        List<Integer> configuredLimits = jdbc.query("""
            SELECT (p.entitlements->>'units')::integer
              FROM saas_subscriptions s
              JOIN saas_plans p ON p.id = s.plan_id
             WHERE s.tenant_id = ? AND s.status IN ('ACTIVE', 'TRIALING')
             ORDER BY s.created_at DESC LIMIT 1
            """, (rs, row) -> {
                int value = rs.getInt(1);
                return rs.wasNull() ? null : value;
            }, tenantId);
        Integer resolvedLimit = configuredLimits.isEmpty() ? null : configuredLimits.get(0);
        if (resolvedLimit == null) {
            List<Integer> freeLimits = jdbc.query("""
                SELECT (entitlements->>'units')::integer FROM saas_plans
                 WHERE code = 'FREE' AND active = TRUE ORDER BY version DESC LIMIT 1
                """, (rs, row) -> {
                    int value = rs.getInt(1);
                    return rs.wasNull() ? null : value;
                });
            resolvedLimit = freeLimits.isEmpty() ? null : freeLimits.get(0);
        }
        if (resolvedLimit == null) return;
        int maxUnits = resolvedLimit;
        if (maxUnits < 1) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                "The current SaaS plan does not allow business units");
        }
        String requestedKey = requestedUnitName == null || requestedUnitName.isBlank()
            ? "__default__" : requestedUnitName.trim().toLowerCase(java.util.Locale.ROOT);
        Integer alreadyExists = jdbc.queryForObject("""
            SELECT COUNT(*) FROM (
                SELECT DISTINCT lower(COALESCE(NULLIF(BTRIM(unit_name), ''), '__default__')) AS unit_key
                  FROM schedulable_resources WHERE tenant_id = ?
            ) units WHERE unit_key = ?
            """, Integer.class, tenantId, requestedKey);
        if (alreadyExists != null && alreadyExists > 0) return;
        Integer unitCount = jdbc.queryForObject("""
            SELECT COUNT(DISTINCT lower(COALESCE(NULLIF(BTRIM(unit_name), ''), '__default__')))
              FROM schedulable_resources WHERE tenant_id = ?
            """, Integer.class, tenantId);
        if (unitCount != null && unitCount >= maxUnits) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                "The current SaaS plan has reached its business-unit limit (" + maxUnits + ")");
        }
    }

    public void requireMinimumLevel(UUID tenantId, String entitlementKey, String requiredLevel) {
        if (!Map.of("reports", List.of("basic", "managerial", "advanced"),
                    "finance", List.of("basic", "standard", "advanced"),
                    "automations", List.of("none", "basic", "advanced"))
                .containsKey(entitlementKey)) {
            throw new IllegalArgumentException("Unsupported plan entitlement: " + entitlementKey);
        }
        List<String> levels = jdbc.query("""
            SELECT p.entitlements->>? FROM saas_subscriptions s
              JOIN saas_plans p ON p.id = s.plan_id
             WHERE s.tenant_id = ? AND s.status IN ('ACTIVE', 'TRIALING')
             ORDER BY s.created_at DESC LIMIT 1
            """, (rs, row) -> rs.getString(1), entitlementKey, tenantId);
        String actual = levels.isEmpty() ? null : levels.get(0);
        if (actual == null) {
            List<String> freeLevels = jdbc.query("""
                SELECT entitlements->>? FROM saas_plans
                 WHERE code = 'FREE' AND active = TRUE ORDER BY version DESC LIMIT 1
                """, (rs, row) -> rs.getString(1), entitlementKey);
            actual = freeLevels.isEmpty() ? null : freeLevels.get(0);
        }
        List<String> allowedLevels = Map.of(
            "reports", List.of("basic", "managerial", "advanced"),
            "finance", List.of("basic", "standard", "advanced"),
            "automations", List.of("none", "basic", "advanced")
        ).get(entitlementKey);
        int actualRank = actual == null ? -1 : allowedLevels.indexOf(actual.toLowerCase(java.util.Locale.ROOT));
        int requiredRank = allowedLevels.indexOf(requiredLevel.toLowerCase(java.util.Locale.ROOT));
        if (requiredRank < 0) throw new IllegalArgumentException("Unsupported required entitlement level");
        if (actualRank < requiredRank) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                "The current SaaS plan does not include this feature level");
        }
    }

    public void requireAiAllowanceAvailable(UUID tenantId) {
        List<Integer> configuredLimits = jdbc.query("""
            SELECT (p.entitlements->>'aiMonthlyAllowance')::integer
              FROM saas_subscriptions s
              JOIN saas_plans p ON p.id = s.plan_id
             WHERE s.tenant_id = ? AND s.status IN ('ACTIVE', 'TRIALING')
             ORDER BY s.created_at DESC LIMIT 1
            """, (rs, row) -> {
                int value = rs.getInt(1);
                return rs.wasNull() ? null : value;
            }, tenantId);
        Integer resolvedLimit = configuredLimits.isEmpty() ? null : configuredLimits.get(0);
        if (resolvedLimit == null) {
            List<Integer> freeLimits = jdbc.query("""
                SELECT (entitlements->>'aiMonthlyAllowance')::integer FROM saas_plans
                 WHERE code = 'FREE' AND active = TRUE ORDER BY version DESC LIMIT 1
                """, (rs, row) -> {
                    int value = rs.getInt(1);
                    return rs.wasNull() ? null : value;
                });
            resolvedLimit = (freeLimits.isEmpty() || freeLimits.get(0) == null) ? 0 : freeLimits.get(0);
        }
        if (resolvedLimit == null || resolvedLimit <= 0) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                "The current SaaS plan does not include an AI monthly quota. Upgrade to Pro or Business to use KOVI AI.");
        }
        int maxAllowance = resolvedLimit;
        Integer usedCount = jdbc.queryForObject("""
            SELECT COUNT(*) FROM tenant_audit_events
             WHERE tenant_id = ?
               AND action = 'KOVI_AI_INTENT_EXTRACTED'
               AND occurred_at >= date_trunc('month', now())
            """, Integer.class, tenantId);
        if (usedCount != null && usedCount >= maxAllowance) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                "The current SaaS plan has reached its monthly AI feature allowance (" + maxAllowance + ")");
        }
    }

    private void requireSeatAvailable(UUID tenantId, UUID invitationId) {
        List<Integer> configuredLimits = jdbc.query("""
            SELECT (p.entitlements->>'teamSeats')::integer
              FROM saas_subscriptions s
              JOIN saas_plans p ON p.id = s.plan_id
             WHERE s.tenant_id = ?
               AND s.status IN ('ACTIVE', 'TRIALING')
             ORDER BY s.created_at DESC
             LIMIT 1
            """, (rs, row) -> {
                int value = rs.getInt(1);
                return rs.wasNull() ? null : value;
            }, tenantId);

        Integer resolvedLimit = configuredLimits.isEmpty() ? null : configuredLimits.get(0);
        if (resolvedLimit == null) {
            List<Integer> freeLimits = jdbc.query("""
                SELECT (entitlements->>'teamSeats')::integer FROM saas_plans
                 WHERE code = 'FREE' AND active = TRUE ORDER BY version DESC LIMIT 1
                """, (rs, row) -> {
                    int value = rs.getInt(1);
                    return rs.wasNull() ? null : value;
                });
            resolvedLimit = freeLimits.isEmpty() ? null : freeLimits.get(0);
        }
        if (resolvedLimit == null) return;
        int maxSeats = resolvedLimit;
        if (maxSeats < 1) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                "The current SaaS plan does not allow team members");
        }

        Integer memberships = jdbc.queryForObject("""
            SELECT COUNT(*) FROM tenant_memberships
             WHERE tenant_id = ? AND status IN ('ACTIVE', 'INVITED')
            """, Integer.class, tenantId);
        Integer pendingInvitations;
        if (invitationId == null) {
            pendingInvitations = jdbc.queryForObject("""
                SELECT COUNT(*) FROM tenant_team_invitations
                 WHERE tenant_id = ? AND status = 'PENDING' AND expires_at > now()
                """, Integer.class, tenantId);
        } else {
            pendingInvitations = jdbc.queryForObject("""
                SELECT COUNT(*) FROM tenant_team_invitations
                 WHERE tenant_id = ? AND id <> ? AND status = 'PENDING' AND expires_at > now()
                """, Integer.class, tenantId, invitationId);
        }
        int committedSeats = (memberships == null ? 0 : memberships)
            + (pendingInvitations == null ? 0 : pendingInvitations);
        if (committedSeats >= maxSeats) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                "The current SaaS plan has reached its team-member limit (" + maxSeats + ")");
        }
    }
}
