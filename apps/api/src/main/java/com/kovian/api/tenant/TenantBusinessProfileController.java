package com.kovian.api.tenant;

import com.kovian.api.tenant.TenantScoped;

import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.net.URI;
import java.time.ZoneId;
import java.util.Locale;
import java.util.Set;
import org.springframework.http.HttpStatus;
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
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/tenants/{tenantSlug}/business-profile")
@TenantScoped
public class TenantBusinessProfileController {
    private static final Set<String> ADMIN_ROLES = Set.of("OWNER", "ADMIN");
    private static final Set<String> BUSINESS_TYPES =
        Set.of("GENERAL", "FITNESS", "BEAUTY", "HEALTH", "EDUCATION", "CONSULTING", "OTHER");
    private final JdbcTemplate jdbc;
    private final TenantAccessService tenantAccess;

    public TenantBusinessProfileController(JdbcTemplate jdbc, TenantAccessService tenantAccess) {
        this.jdbc = jdbc;
        this.tenantAccess = tenantAccess;
    }

    @GetMapping
    public BusinessProfileView get(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        return jdbc.query("""
            SELECT COALESCE(p.business_type, 'GENERAL') AS business_type,
                   p.phone, p.website,
                   COALESCE(tz.timezone_id, p.timezone, 'UTC') AS timezone
              FROM tenants t
              LEFT JOIN tenant_business_profiles p ON p.tenant_id = t.id
              LEFT JOIN tenant_timezone_settings tz ON tz.tenant_id = t.id
             WHERE t.id = ? AND t.slug = ?
            """, (rs, row) -> new BusinessProfileView(rs.getString("business_type"),
                rs.getString("phone"), rs.getString("website"), rs.getString("timezone")),
            tenant.tenantId(), tenantSlug).stream().findFirst().orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Business profile was not found"));
    }

    @PutMapping
    @Transactional
    public BusinessProfileView update(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @Valid @RequestBody UpdateBusinessProfileRequest request) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        if (!ADMIN_ROLES.contains(tenant.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                "Owner or admin role is required to change business profile");
        }
        String businessType = request.businessType().trim().toUpperCase(Locale.ROOT);
        if (!BUSINESS_TYPES.contains(businessType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported business type");
        }
        String timezone = request.timezone().trim();
        try {
            ZoneId.of(timezone);
        } catch (RuntimeException invalidZone) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid IANA timezone");
        }
        String website = normalizeWebsite(request.website());
        String phone = request.phone() == null || request.phone().isBlank() ? null : request.phone().trim();
        jdbc.update("""
            INSERT INTO tenant_business_profiles (tenant_id, business_type, phone, website, timezone, updated_at)
            VALUES (?, ?, ?, ?, ?, now())
            ON CONFLICT (tenant_id) DO UPDATE
                SET business_type = EXCLUDED.business_type,
                    phone = EXCLUDED.phone,
                    website = EXCLUDED.website,
                    timezone = EXCLUDED.timezone,
                    updated_at = now()
            """, tenant.tenantId(), businessType, phone, website, timezone);
        jdbc.update("""
            INSERT INTO tenant_timezone_settings (tenant_id, timezone_id, updated_at)
            VALUES (?, ?, now())
            ON CONFLICT (tenant_id) DO UPDATE
                SET timezone_id = EXCLUDED.timezone_id, updated_at = now()
            """, tenant.tenantId(), timezone);
        jdbc.update("""
            INSERT INTO tenant_audit_events (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)
            VALUES (?, ?, 'TENANT_BUSINESS_PROFILE_UPDATED', 'TENANT_BUSINESS_PROFILE', ?, CAST(? AS jsonb))
            """, tenant.tenantId(), tenant.membershipId(), tenant.tenantId(),
            "{\"businessType\":\"" + businessType + "\",\"timezone\":\"" + timezone + "\"}");
        return new BusinessProfileView(businessType, phone, website, timezone);
    }

    private static String normalizeWebsite(String value) {
        if (value == null || value.isBlank()) return null;
        String website = value.trim();
        try {
            URI uri = URI.create(website);
            if (!(("https".equalsIgnoreCase(uri.getScheme())) || ("http".equalsIgnoreCase(uri.getScheme())))
                    || uri.getHost() == null || uri.getUserInfo() != null
                    || uri.getRawQuery() != null || uri.getRawFragment() != null
                    || website.length() > 500) throw new IllegalArgumentException();
        } catch (RuntimeException invalidUri) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Website must be a valid HTTP or HTTPS URL without credentials, query or fragment");
        }
        return website;
    }

    public record UpdateBusinessProfileRequest(
        @NotBlank @Size(max = 32) String businessType,
        @Size(max = 40) String phone,
        @Size(max = 500) @Pattern(regexp = "^(https?://[^\\s/?#]+[^\\s]*)?$") String website,
        @NotBlank @Size(max = 80) String timezone
    ) {}
    public record BusinessProfileView(String businessType, String phone, String website, String timezone) {}
}
