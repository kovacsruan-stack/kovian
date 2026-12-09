package com.kovian.api.updater;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kovian.api.updater.UpdateCenterModels.*;
import java.io.File;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import javax.sql.DataSource;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class KovianUpdateCenterIntegrationTest {

    @TempDir
    Path tempDir;

    private JdbcTemplate jdbc;
    private ObjectMapper objectMapper;
    private ArtifactStorageService storageService;
    private ReleaseManagerService releaseManager;
    private UpdateInstallationService installationService;
    private TransactionTemplate transactionTemplate;
    private boolean databaseConfigured = false;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        storageService = new ArtifactStorageService(tempDir.toString(), "");

        String url = System.getenv("KOVIAN_TEST_DATABASE_URL");
        String username = System.getenv("KOVIAN_TEST_DATABASE_USERNAME");
        String password = System.getenv("KOVIAN_TEST_DATABASE_PASSWORD");

        databaseConfigured = (url != null && !url.isBlank() && username != null && !username.isBlank() && password != null);

        if (databaseConfigured) {
            DriverManagerDataSource ds = new DriverManagerDataSource(url, username, password);
            jdbc = new JdbcTemplate(ds);
            transactionTemplate = new TransactionTemplate(new DataSourceTransactionManager(ds));
            releaseManager = new ReleaseManagerService(jdbc, objectMapper, storageService);
            installationService = new UpdateInstallationService(jdbc, objectMapper);
        }
    }

    @Test
    void semverPrecedenceComparison() {
        assertTrue(ReleaseManagerService.compareSemver("2.0.1", "2.0.0") > 0);
        assertTrue(ReleaseManagerService.compareSemver("2.1.0", "2.0.9") > 0);
        assertTrue(ReleaseManagerService.compareSemver("3.0.0", "2.9.9") > 0);
        assertEquals(0, ReleaseManagerService.compareSemver("2.0.0", "2.0.0"));
        assertTrue(ReleaseManagerService.compareSemver("1.9.9", "2.0.0") < 0);
        assertTrue(ReleaseManagerService.compareSemver("2.0.0", "2.0.0-beta.1") > 0);
    }

    @Test
    void completeReleasePublishAndDiscoveryFlow() throws Exception {
        Assumptions.assumeTrue(databaseConfigured, "Database required for release publish and discovery integration test");
        Assumptions.assumeTrue(
            System.getenv("KOVIAN_UPDATER_PRIVATE_KEY") != null && !System.getenv("KOVIAN_UPDATER_PRIVATE_KEY").isBlank(),
            "A dedicated integration signing key is required for release publication; no placeholder signature is accepted."
        );

        String uniqueVer = "2.0." + (int)(System.currentTimeMillis() % 10000);
        String artifactUri = uniqueVer + "/desktop";
        Path artifactPath = tempDir.resolve(uniqueVer).resolve("desktop");
        Files.createDirectories(artifactPath.getParent());
        Files.write(artifactPath, "KOVIAN-TEST-ARTIFACT".getBytes(StandardCharsets.UTF_8));
        String artifactSha256 = ArtifactStorageService.computeSha256(artifactPath);
        long artifactSize = Files.size(artifactPath);

        // 1. Criar release draft
        CreateReleaseDraftRequest draftReq = new CreateReleaseDraftRequest(
            uniqueVer,
            ReleaseChannel.BETA,
            36,
            34,
            "2.0.0",
            null,
            "Melhorias operacionais Studio RK",
            Map.of("changes", List.of("Update Center integrado")),
            false
        );

        UUID releaseId = inRuntimeTransaction(() -> releaseManager.createDraft(draftReq));
        assertNotNull(releaseId);

        // 2. Attach the exact disposable artifact whose digest and size were computed above.
        runInRuntimeTransaction(() -> releaseManager.attachComponent(releaseId, new AttachComponentRequest(
            "desktop",
            uniqueVer,
            artifactUri,
            artifactSha256,
            artifactSize,
            null,
            "application/octet-stream"
        )));

        // 3. Enforce the release approval lifecycle before publication.
        inRuntimeTransaction(() -> { releaseManager.submitForReview(releaseId); return null; });
        inRuntimeTransaction(() -> { releaseManager.approveRelease(releaseId, "KOVIAN-INTEGRATION-TEST"); return null; });

        // 4. Publish the approved release using the ephemeral Ed25519 integration key.
        ReleaseManifestDto manifest = inRuntimeTransaction(() -> releaseManager.publishRelease(releaseId, new PublishReleaseRequest(
            ReleaseChannel.BETA,
            "windows-x64",
            "KOVIAN-INTEGRATION-TEST",
            null
        )));

        assertNotNull(manifest);
        assertEquals(uniqueVer, manifest.release().version());
        assertEquals("BETA", manifest.release().channel());
        assertNotNull(manifest.signature());

        // 4. Testar consulta por cliente na versão 2.0.0
        Optional<ReleaseManifestDto> updateFound = inRuntimeTransaction(() -> releaseManager.findLatestCompatibleRelease("BETA", "windows-x64", "2.0.0"));
        assertTrue(updateFound.isPresent());

        // 5. Testar anti-downgrade (cliente já na versão alvo não recebe a mesma versão)
        Optional<ReleaseManifestDto> alreadyUpToDate = inRuntimeTransaction(() -> releaseManager.findLatestCompatibleRelease("BETA", "windows-x64", uniqueVer));
        assertFalse(alreadyUpToDate.isPresent());

        // 6. Testar suspensão imediata de release
        runInRuntimeTransaction(() -> releaseManager.suspendRelease(releaseId, "Integration containment test"));
    }

    private <T> T inRuntimeTransaction(Supplier<T> operation) {
        return transactionTemplate.execute(status -> {
            jdbc.execute("SET LOCAL ROLE kovian_app");
            String effectiveRole = jdbc.queryForObject("SELECT current_user", String.class);
            assertEquals("kovian_app", effectiveRole, "Integration operation must execute as restricted runtime role.");
            return operation.get();
        });
    }

    private void runInRuntimeTransaction(Runnable operation) {
        transactionTemplate.executeWithoutResult(status -> {
            jdbc.execute("SET LOCAL ROLE kovian_app");
            String effectiveRole = jdbc.queryForObject("SELECT current_user", String.class);
            assertEquals("kovian_app", effectiveRole, "Integration operation must execute as restricted runtime role.");
            operation.run();
        });
    }

    private UUID resolveOrCreateTestTenant() {
        List<UUID> existing = jdbc.query("SELECT id FROM tenants LIMIT 1", (rs, i) -> (UUID) rs.getObject("id"));
        if (!existing.isEmpty()) {
            return existing.get(0);
        }
        UUID tenantId = UUID.randomUUID();
        jdbc.update("INSERT INTO tenants (id, display_name, slug) VALUES (?, 'Studio RK Test', 'studio-rk-test')", tenantId);
        return tenantId;
    }

    @Test
    void updatePolicyDefaultsAndTenantCustomization() {
        Assumptions.assumeTrue(databaseConfigured, "Database required for update policy integration test");

        UUID tenantId = resolveOrCreateTestTenant();

        // Política padrão para Studio RK
        UpdatePolicyDto defaultPolicy = inRuntimeTransaction(() -> installationService.getEffectivePolicy(tenantId));
        assertNotNull(defaultPolicy);
        assertEquals("BETA", defaultPolicy.channel());
        assertTrue(defaultPolicy.autoDownload());
        assertTrue(defaultPolicy.requireAdminApproval());
        assertTrue(defaultPolicy.autoRecoveryEnabled());

        // Salvar política customizada
        UpdatePolicyDto updated = inRuntimeTransaction(
            () -> installationService.savePolicy(tenantId, "STABLE", false, true)
        );
        assertEquals("STABLE", updated.channel());
        assertFalse(updated.autoDownload());
    }

    @Test
    void installationLifecycleAndEventAuditing() {
        Assumptions.assumeTrue(databaseConfigured, "Database required for installation lifecycle integration test");

        UUID tenantId = resolveOrCreateTestTenant();
        CreateInstallationRequest req = new CreateInstallationRequest(
            tenantId,
            "desktop-rk-client-01",
            "2.0.0",
            "2.0.1",
            "BETA",
            "IDLE",
            Map.of("os", "Windows 11")
        );

        UUID installId = inRuntimeTransaction(() -> installationService.registerInstallationAttempt(req));
        assertNotNull(installId);

        // Transições de ciclo de vida
        runInRuntimeTransaction(() -> {
            installationService.updateInstallationLifecycle(tenantId, installId, "DOWNLOAD_COMPLETED", null, null, null);
            installationService.recordEvent(installId, tenantId, "UPDATE_DOWNLOAD_COMPLETED", "corr-101", Map.of("bytes", 45000000));
            installationService.updateInstallationLifecycle(tenantId, installId, "INSTALL_APPROVED", "Studio RK Owner", null, null);
            installationService.recordEvent(installId, tenantId, "UPDATE_INSTALL_APPROVED", "corr-102", Map.of("approver", "Studio RK Owner"));
            installationService.updateInstallationLifecycle(tenantId, installId, "INSTALLED_SUCCESSFULLY", null, null, null);
            installationService.recordEvent(installId, tenantId, "UPDATE_COMPLETED", "corr-103", Map.of("status", "SUCCESS"));
        });

        List<UpdateInstallationRecord> history = inRuntimeTransaction(
            () -> installationService.listHistory(tenantId, 10, 0)
        );
        assertFalse(history.isEmpty());
        assertEquals("INSTALLED_SUCCESSFULLY", history.get(0).lifecycleState());
        assertEquals("Studio RK Owner", history.get(0).approvedBy());
        assertNotNull(history.get(0).downloadedAt());
        assertNotNull(history.get(0).approvedAt());
        assertNotNull(history.get(0).completedAt());
    }
}
