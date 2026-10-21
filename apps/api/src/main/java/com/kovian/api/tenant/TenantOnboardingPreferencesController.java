package com.kovian.api.tenant;

import com.kovian.api.tenant.TenantScoped;

import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.CurrentSecurityContext;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tenants/{tenantSlug}/onboarding-preferences")
@TenantScoped
public class TenantOnboardingPreferencesController {
    private final JdbcTemplate jdbc;
    private final TenantAccessService tenantAccess;

    public TenantOnboardingPreferencesController(JdbcTemplate jdbc, TenantAccessService tenantAccess) {
        this.jdbc = jdbc;
        this.tenantAccess = tenantAccess;
    }

    @GetMapping
    public OnboardingPreferences get(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug) {
        TenantMembership member = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        return jdbc.query("""
            SELECT checklist_dismissed, guide_open, guide_step
              FROM tenant_membership_onboarding_preferences
             WHERE membership_id = ?
            """, (rs, row) -> new OnboardingPreferences(rs.getBoolean("checklist_dismissed"),
                rs.getBoolean("guide_open"), rs.getInt("guide_step"), true),
            member.membershipId()).stream().findFirst().orElse(new OnboardingPreferences(false, true, 0, false));
    }

    @PutMapping
    @Transactional
    public OnboardingPreferences update(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @Valid @RequestBody UpdateOnboardingPreferences request) {
        TenantMembership member = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        jdbc.update("""
            INSERT INTO tenant_membership_onboarding_preferences
                (membership_id, checklist_dismissed, guide_open, guide_step, updated_at)
            VALUES (?, ?, ?, ?, now())
            ON CONFLICT (membership_id) DO UPDATE
                SET checklist_dismissed = EXCLUDED.checklist_dismissed,
                    guide_open = EXCLUDED.guide_open,
                    guide_step = EXCLUDED.guide_step,
                    updated_at = now()
            """, member.membershipId(), request.dismissed(), request.guideOpen(), request.guideStep());
        return new OnboardingPreferences(request.dismissed(), request.guideOpen(), request.guideStep(), true);
    }

    public record UpdateOnboardingPreferences(
        boolean dismissed,
        boolean guideOpen,
        @Min(0) @Max(4) int guideStep
    ) {}
    public record OnboardingPreferences(boolean dismissed, boolean guideOpen, int guideStep, boolean initialized) {}
}
