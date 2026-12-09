package com.kovian.api.tenant;

import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import jakarta.validation.Valid;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Iterator;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.CurrentSecurityContext;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;

@RestController
@RequestMapping("/api/tenants/{tenantSlug}/branding")
@TenantScoped
public class TenantBrandingController {
    private static final String DEFAULT_SHORT_NAME = "KO";
    private static final String DEFAULT_ACCENT_COLOR = "#6B5CE7";

    private final JdbcTemplate jdbc;
    private final TenantAccessService tenantAccess;

    public TenantBrandingController(JdbcTemplate jdbc, TenantAccessService tenantAccess) {
        this.jdbc = jdbc;
        this.tenantAccess = tenantAccess;
    }

    @GetMapping
    public BrandingView get(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        List<BrandingView> results = jdbc.query("""
            SELECT t.slug,
                   COALESCE(b.business_name, t.display_name) AS business_name,
                   COALESCE(b.short_name, ?) AS short_name,
                   COALESCE(b.accent_color, ?) AS accent_color,
                   (b.tenant_id IS NOT NULL) AS customized,
                   (b.logo_data IS NOT NULL) AS logo_uploaded
              FROM tenants t
              LEFT JOIN tenant_branding b ON b.tenant_id = t.id
             WHERE t.id = ? AND t.slug = ? AND t.status = 'ACTIVE'
            """, (rs, row) -> new BrandingView(
                rs.getString("slug"),
                rs.getString("business_name"),
                rs.getString("short_name"),
                rs.getString("accent_color"),
                rs.getBoolean("customized"),
                rs.getBoolean("logo_uploaded")
            ), DEFAULT_SHORT_NAME, DEFAULT_ACCENT_COLOR, tenant.tenantId(), tenantSlug);
        if (results.size() != 1) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Tenant branding was not found");
        }
        return results.get(0);
    }

    @PutMapping
    @Transactional
    public BrandingView update(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @Valid @RequestBody UpdateBrandingRequest request) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireBrandingAdmin(tenant);

        String shortName = request.shortName().trim().toUpperCase(Locale.ROOT);
        String accentColor = request.accentColor().trim().toUpperCase(Locale.ROOT);
        jdbc.update("""
            INSERT INTO tenant_branding (tenant_id, business_name, short_name, accent_color, updated_at)
            VALUES (?, ?, ?, ?, now())
            ON CONFLICT (tenant_id) DO UPDATE
                SET business_name = EXCLUDED.business_name,
                    short_name = EXCLUDED.short_name,
                    accent_color = EXCLUDED.accent_color,
                    updated_at = now()
            """, tenant.tenantId(), request.businessName().trim(), shortName, accentColor);
        jdbc.update("""
            INSERT INTO tenant_audit_events (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)
            VALUES (?, ?, 'TENANT_BRANDING_UPDATED', 'TENANT_BRANDING', ?, '{}'::jsonb)
            """, tenant.tenantId(), tenant.membershipId(), tenant.tenantId());

        Boolean logoUploaded = jdbc.queryForObject(
            "SELECT logo_data IS NOT NULL FROM tenant_branding WHERE tenant_id = ?",
            Boolean.class, tenant.tenantId());
        return new BrandingView(tenantSlug, request.businessName().trim(), shortName, accentColor, true,
            Boolean.TRUE.equals(logoUploaded));
    }

    @PutMapping(value = "/logo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Transactional
    public LogoView uploadLogo(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @RequestPart("file") MultipartFile file) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireBrandingAdmin(tenant);
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a PNG or JPEG logo file");
        }
        if (file.getSize() > 524288) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Logo must be 512 KiB or smaller");
        }
        final byte[] data;
        try {
            data = file.getBytes();
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unable to read the uploaded logo");
        }
        String mimeType = detectLogoMimeType(data);
        validateLogoImage(data);
        String sha256 = sha256(data);
        int changed = jdbc.update("""
            INSERT INTO tenant_branding
                (tenant_id, business_name, short_name, accent_color, logo_mime_type, logo_data, logo_sha256, logo_updated_at, updated_at)
            SELECT t.id, t.display_name, 'KO', '#6B5CE7', ?, ?, ?, now(), now()
              FROM tenants t WHERE t.id = ? AND t.slug = ? AND t.status = 'ACTIVE'
            ON CONFLICT (tenant_id) DO UPDATE
                SET logo_mime_type = EXCLUDED.logo_mime_type,
                    logo_data = EXCLUDED.logo_data,
                    logo_sha256 = EXCLUDED.logo_sha256,
                    logo_updated_at = now(),
                    updated_at = now()
            """, mimeType, data, sha256, tenant.tenantId(), tenantSlug);
        if (changed != 1) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Workspace not found");
        jdbc.update("""
            INSERT INTO tenant_audit_events
                (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)
            VALUES (?, ?, 'TENANT_LOGO_UPLOADED', 'TENANT_BRANDING', ?, CAST(? AS jsonb))
            """, tenant.tenantId(), tenant.membershipId(), tenant.tenantId(),
            "{\"mimeType\":\"" + mimeType + "\",\"sizeBytes\":" + data.length + ",\"sha256\":\"" + sha256 + "\"}");
        return new LogoView(true, mimeType, data.length, sha256);
    }

    @GetMapping("/logo")
    public ResponseEntity<byte[]> getLogo(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        List<LogoBinary> logos = jdbc.query("""
            SELECT logo_mime_type, logo_data FROM tenant_branding
             WHERE tenant_id = ? AND logo_data IS NOT NULL
            """, (rs, row) -> new LogoBinary(rs.getString("logo_mime_type"), rs.getBytes("logo_data")),
            tenant.tenantId());
        if (logos.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No logo has been uploaded");
        LogoBinary logo = logos.get(0);
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(logo.mimeType()))
            .header("X-Content-Type-Options", "nosniff")
            .cacheControl(CacheControl.noStore())
            .body(logo.data());
    }

    @DeleteMapping("/logo")
    @Transactional
    public void deleteLogo(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireBrandingAdmin(tenant);
        int changed = jdbc.update("""
            UPDATE tenant_branding
               SET logo_mime_type = NULL, logo_data = NULL, logo_sha256 = NULL,
                   logo_updated_at = NULL, updated_at = now()
             WHERE tenant_id = ? AND logo_data IS NOT NULL
            """, tenant.tenantId());
        if (changed == 0) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No logo has been uploaded");
        jdbc.update("""
            INSERT INTO tenant_audit_events
                (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)
            VALUES (?, ?, 'TENANT_LOGO_DELETED', 'TENANT_BRANDING', ?, '{}'::jsonb)
            """, tenant.tenantId(), tenant.membershipId(), tenant.tenantId());
    }

    private static void requireBrandingAdmin(TenantMembership tenant) {
        if (!Set.of("OWNER", "ADMIN").contains(tenant.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Owner or admin role is required to change branding");
        }
    }

    private static String detectLogoMimeType(byte[] data) {
        if (data.length >= 8 && (data[0] & 0xff) == 0x89 && data[1] == 0x50 && data[2] == 0x4e
                && data[3] == 0x47 && data[4] == 0x0d && data[5] == 0x0a && data[6] == 0x1a && data[7] == 0x0a) {
            return "image/png";
        }
        if (data.length >= 3 && (data[0] & 0xff) == 0xff && (data[1] & 0xff) == 0xd8
                && (data[2] & 0xff) == 0xff) {
            return "image/jpeg";
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only real PNG and JPEG raster logos are supported");
    }

    private static void validateLogoImage(byte[] data) {
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(data))) {
            if (input == null) throw new IllegalArgumentException("Invalid image stream");
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw new IllegalArgumentException("No raster image reader");
            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width < 1 || height < 1 || width > 2048 || height > 2048 || (long) width * height > 4_194_304L) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Logo dimensions must not exceed 2048 by 2048 pixels");
                }
                if (reader.read(0) == null) throw new IllegalArgumentException("Image cannot be decoded");
            } finally {
                reader.dispose();
            }
        } catch (ResponseStatusException exception) {
            throw exception;
        } catch (IOException | RuntimeException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The uploaded logo is not a valid PNG or JPEG image");
        }
    }

    private static String sha256(byte[] data) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is unavailable", impossible);
        }
    }

    public record LogoView(boolean uploaded, String mimeType, int sizeBytes, String sha256) {}
    private record LogoBinary(String mimeType, byte[] data) {}

    public record UpdateBrandingRequest(
        @NotBlank @Size(max = 180) String businessName,
        @NotBlank @Pattern(regexp = "(?i)^[a-z0-9]{1,3}$") String shortName,
        @NotBlank @Pattern(regexp = "^#[0-9a-fA-F]{6}$") String accentColor
    ) {}

    public record BrandingView(
        String tenantSlug,
        String businessName,
        String shortName,
        String accentColor,
        boolean customized,
        boolean logoUploaded
    ) {}
}
