package com.kovian.api.tenant;

import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/public/booking/{tenantSlug}")
public class PublicTenantBrandingController {
    private final JdbcTemplate jdbc;

    public PublicTenantBrandingController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/branding")
    public PublicBrandingView getBranding(@PathVariable String tenantSlug) {
        List<PublicBrandingView> results = jdbc.query("""
            SELECT COALESCE(b.business_name, t.display_name) AS business_name,
                   COALESCE(b.short_name, 'KO') AS short_name,
                   COALESCE(b.accent_color, '#6B5CE7') AS accent_color,
                   (b.logo_data IS NOT NULL) AS logo_available
              FROM tenants t
              JOIN tenant_public_booking_settings p ON p.tenant_id = t.id AND p.enabled = TRUE
              LEFT JOIN tenant_branding b ON b.tenant_id = t.id
             WHERE t.slug = ? AND t.status = 'ACTIVE'
            """, (rs, row) -> new PublicBrandingView(rs.getString("business_name"),
                rs.getString("short_name"), rs.getString("accent_color"), rs.getBoolean("logo_available")),
            tenantSlug);
        if (results.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND,
            "Public booking is not available");
        return results.get(0);
    }

    @GetMapping("/logo")
    public ResponseEntity<byte[]> getLogo(@PathVariable String tenantSlug) {
        List<PublicLogo> results = jdbc.query("""
            SELECT b.logo_mime_type, b.logo_data
              FROM tenants t
              JOIN tenant_public_booking_settings p ON p.tenant_id = t.id AND p.enabled = TRUE
              JOIN tenant_branding b ON b.tenant_id = t.id AND b.logo_data IS NOT NULL
             WHERE t.slug = ? AND t.status = 'ACTIVE'
            """, (rs, row) -> new PublicLogo(rs.getString("logo_mime_type"), rs.getBytes("logo_data")),
            tenantSlug);
        if (results.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND,
            "Public logo is not available");
        PublicLogo logo = results.get(0);
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(logo.mimeType()))
            .header("X-Content-Type-Options", "nosniff")
            .cacheControl(CacheControl.noCache().cachePrivate())
            .body(logo.data());
    }

    public record PublicBrandingView(String businessName, String shortName,
        String accentColor, boolean logoAvailable) {}
    private record PublicLogo(String mimeType, byte[] data) {}
}
