package com.kovian.api.tenant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class TenantBrandingControllerTest {
    @Mock JdbcTemplate jdbc;
    @Mock TenantAccessService tenantAccess;

    private TenantBrandingController controller;
    private final UUID tenantId = UUID.fromString("00000000-0000-0000-0000-000000000111");
    private final UUID membershipId = UUID.fromString("00000000-0000-0000-0000-000000000222");

    @BeforeEach
    void setUp() {
        controller = new TenantBrandingController(jdbc, tenantAccess);
    }

    @Test
    void ownerCanSaveNormalizedBrandingScopedToResolvedTenant() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "OWNER", membershipId));
        var request = new TenantBrandingController.UpdateBrandingRequest(
            "  Atelier Demo  ", "ad1", "#ab12ef");

        var response = controller.update(null, "atelier-demo", request);

        assertEquals("Atelier Demo", response.businessName());
        assertEquals("AD1", response.shortName());
        assertEquals("#AB12EF", response.accentColor());
        assertTrue(response.customized());
        verify(jdbc).update(any(String.class), eq(tenantId), eq("Atelier Demo"), eq("AD1"), eq("#AB12EF"));
    }

    @Test
    void staffCannotChangeTenantBranding() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "STAFF", membershipId));

        try {
            controller.update(null, "atelier-demo",
                new TenantBrandingController.UpdateBrandingRequest("Atelier Demo", "AD", "#ABCDEF"));
        } catch (ResponseStatusException exception) {
            assertEquals(403, exception.getStatusCode().value());
            return;
        }
        throw new AssertionError("Staff must not be allowed to change tenant branding");
    }

    @Test
    void ownerCanUploadAValidSmallPngAndTheControllerAuditsBothWrites() throws Exception {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "OWNER", membershipId));
        java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(
            1, 1, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        java.io.ByteArrayOutputStream output = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(image, "png", output);
        var file = new org.springframework.mock.web.MockMultipartFile(
            "file", "logo.png", "image/png", output.toByteArray());
        org.mockito.Mockito.when(jdbc.update(any(String.class), any(Object[].class))).thenReturn(1);

        var result = controller.uploadLogo(null, "atelier-demo", file);

        assertTrue(result.uploaded());
        assertEquals("image/png", result.mimeType());
        assertEquals(output.size(), result.sizeBytes());
        assertEquals(64, result.sha256().length());
        org.mockito.Mockito.verify(jdbc, org.mockito.Mockito.times(2))
            .update(any(String.class), any(Object[].class));
    }

    @Test
    void staffCannotUploadLogo() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "STAFF", membershipId));
        var file = new org.springframework.mock.web.MockMultipartFile(
            "file", "logo.png", "image/png", new byte[] {1, 2, 3});
        try {
            controller.uploadLogo(null, "atelier-demo", file);
        } catch (ResponseStatusException exception) {
            assertEquals(403, exception.getStatusCode().value());
            org.mockito.Mockito.verifyNoInteractions(jdbc);
            return;
        }
        throw new AssertionError("Staff must not upload tenant branding logos");
    }

    @Test
    void rejectsUnsupportedLogoPayloadBeforeDatabaseMutation() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "OWNER", membershipId));
        var file = new org.springframework.mock.web.MockMultipartFile(
            "file", "logo.svg", "image/svg+xml", "<svg xmlns='http://www.w3.org/2000/svg'></svg>".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        try {
            controller.uploadLogo(null, "atelier-demo", file);
        } catch (ResponseStatusException exception) {
            assertEquals(400, exception.getStatusCode().value());
            org.mockito.Mockito.verifyNoInteractions(jdbc);
            return;
        }
        throw new AssertionError("SVG and unrecognized file contents must be rejected");
    }

    @Test
    void rejectsOversizedLogoBeforeReadingOrPersistingIt() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "OWNER", membershipId));
        var file = new org.springframework.mock.web.MockMultipartFile(
            "file", "logo.png", "image/png", new byte[524289]);
        try {
            controller.uploadLogo(null, "atelier-demo", file);
        } catch (ResponseStatusException exception) {
            assertEquals(413, exception.getStatusCode().value());
            org.mockito.Mockito.verifyNoInteractions(jdbc);
            return;
        }
        throw new AssertionError("Oversized logo must be rejected");
    }
}
