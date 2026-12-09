package com.kovian.api.desktop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kovian.api.desktop.KovianAutoUpdateService.AutoUpdateDecisionResult;
import com.kovian.api.desktop.KovianAutoUpdateService.AutoUpdateStatusView;
import com.kovian.api.desktop.KovianAutoUpdateService.PersistedUpdateState;
import com.kovian.api.desktop.KovianAutoUpdateService.ReleaseManifestEvaluationRequest;
import com.kovian.api.desktop.KovianAutoUpdateService.UpdateEvaluationResult;
import com.kovian.api.desktop.KovianAutoUpdateService.UpdateHistoryEntry;
import com.kovian.api.desktop.KovianAutoUpdateService.UpdateUserDecisionRequest;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class KovianAutoUpdateServiceTest {

    @TempDir
    Path tempDir;

    private ObjectMapper objectMapper;
    private WindowsDpapiCredentialVault credentialVault;
    private KovianAutoUpdateService service;

    @BeforeEach
    void setUp() {
        System.setProperty("kovian.updater.enable-test-simulations", "true");
        objectMapper = new ObjectMapper();
        credentialVault = new WindowsDpapiCredentialVault(tempDir.toString(), objectMapper);
        service = new KovianAutoUpdateService(
            credentialVault,
            objectMapper,
            tempDir.toString(),
            "",
            "https://releases.kovian.internal/desktop/latest.json"
        );
    }

    private void seedStagedState(String installedVersion, String targetVersion, String lifecycleState) throws Exception {
        seedStagedState(installedVersion, targetVersion, lifecycleState, "INSTALL_REQUESTED".equals(lifecycleState) ? "same-idempotency-key-777" : null);
    }

    private void seedStagedState(String installedVersion, String targetVersion, String lifecycleState, String activeAttemptId) throws Exception {
        Path stateFile = tempDir.resolve("update-state.v1.json");
        PersistedUpdateState state = new PersistedUpdateState(
            installedVersion,
            "STABLE",
            lifecycleState,
            targetVersion,
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            null,
            "2026-11-07T12:00:00Z",
            null,
            activeAttemptId
        );
        Files.writeString(stateFile, objectMapper.writeValueAsString(state), StandardCharsets.UTF_8);
    }

    @Test
    void solicitationWithoutConfirmationLeavesInstalledVersionUnchanged() throws Exception {
        seedStagedState("1.0.0", "1.1.0", "STAGED_READY_TO_INSTALL");

        UpdateUserDecisionRequest request = new UpdateUserDecisionRequest(
            "INSTALL_NOW",
            false,
            false,
            "1.1.0",
            null,
            null,
            "attempt-req-12345",
            null,
            null
        );

        AutoUpdateDecisionResult result = service.applyUserDecision(request);

        // Result indicates intent registered, NOT installation completed
        assertTrue(result.accepted());
        assertEquals("INSTALL_REQUESTED", result.lifecycleState());
        assertFalse(result.restartTriggered());

        // CRITICAL P0 CHECK: installedVersion must remain 1.0.0!
        AutoUpdateStatusView status = service.getStatus();
        assertEquals("1.0.0", status.installedDesktopVersion(), "installedVersion must NOT advance on solicitation!");
        assertEquals("1.1.0", status.availableVersion());
        assertEquals("INSTALL_REQUESTED", status.lifecycleState());

        // History check: INSTALL_REQUESTED entry recorded, NOT INSTALLED_SUCCESSFULLY
        List<UpdateHistoryEntry> history = service.readHistory();
        assertFalse(history.isEmpty());
        assertEquals("INSTALL_REQUESTED", history.get(0).eventType());
        assertEquals("attempt-req-12345", history.get(0).id());
        assertTrue(history.stream().noneMatch(e -> "INSTALLED_SUCCESSFULLY".equals(e.eventType())));
        assertTrue(history.stream().noneMatch(e -> "UPDATE_APPLIED".equals(e.eventType())));
    }

    @Test
    void installationFailureLeavesInstalledVersionUnchanged() throws Exception {
        seedStagedState("1.0.0", "1.1.0", "STAGED_READY_TO_INSTALL");

        UpdateUserDecisionRequest request = new UpdateUserDecisionRequest(
            "INSTALL_NOW",
            false,
            true, // simulate failure
            "1.1.0",
            null,
            null,
            "attempt-fail-99",
            null,
            null
        );

        AutoUpdateDecisionResult result = service.applyUserDecision(request);

        assertFalse(result.accepted());
        assertEquals("INSTALL_FAILED", result.lifecycleState());
        assertFalse(result.restartTriggered());

        AutoUpdateStatusView status = service.getStatus();
        assertEquals("1.0.0", status.installedDesktopVersion(), "installedVersion must remain 1.0.0 on failure!");
        assertEquals("INSTALL_FAILED", status.lifecycleState());
    }

    @Test
    void confirmationWithMatchingVersionUpdatesInstalledVersion() throws Exception {
        seedStagedState("1.0.0", "1.1.0", "INSTALL_REQUESTED", "attempt-confirm-001");

        UpdateUserDecisionRequest confirmRequest = new UpdateUserDecisionRequest(
            "CONFIRM_INSTALLATION",
            false,
            false,
            "1.1.0",
            "1.1.0", // running version matches target!
            "1.1.0",
            "attempt-confirm-001",
            true,
            null
        );

        AutoUpdateDecisionResult result = service.confirmInstallation(confirmRequest);

        assertTrue(result.accepted());
        assertEquals("UP_TO_DATE", result.lifecycleState());

        // CRITICAL CHECK: installedVersion is now updated to 1.1.0!
        AutoUpdateStatusView status = service.getStatus();
        assertEquals("1.1.0", status.installedDesktopVersion());
        assertNull(status.availableVersion());
        assertEquals("UP_TO_DATE", status.lifecycleState());

        List<UpdateHistoryEntry> history = service.readHistory();
        assertFalse(history.isEmpty());
        assertEquals("UPDATE_APPLIED", history.get(0).eventType());
        assertEquals("1.1.0", history.get(0).toVersion());
    }

    @Test
    void confirmationWithDivergentVersionFailsClosed() throws Exception {
        seedStagedState("1.0.0", "1.1.0", "INSTALL_REQUESTED", "attempt-divergent-002");

        UpdateUserDecisionRequest divergentRequest = new UpdateUserDecisionRequest(
            "CONFIRM_INSTALLATION",
            false,
            false,
            "1.1.0", // target
            "1.0.0", // still running old version!
            "1.0.0",
            "attempt-divergent-002",
            false,
            "Instalação cancelada ou rejeitada pelo sistema operacional"
        );

        AutoUpdateDecisionResult result = service.confirmInstallation(divergentRequest);

        assertFalse(result.accepted());
        assertEquals("INSTALLATION_NOT_CONFIRMED", result.lifecycleState());

        // CRITICAL CHECK: installedVersion must remain 1.0.0!
        AutoUpdateStatusView status = service.getStatus();
        assertEquals("1.0.0", status.installedDesktopVersion());
        assertEquals("INSTALLATION_NOT_CONFIRMED", status.lifecycleState());

        List<UpdateHistoryEntry> history = service.readHistory();
        assertEquals("INSTALLATION_NOT_CONFIRMED", history.get(0).eventType());
        assertTrue(history.get(0).summary().contains("Instalação cancelada ou rejeitada"));
    }

    @Test
    void repeatedConfirmationIsIdempotent() throws Exception {
        seedStagedState("1.0.0", "1.1.0", "INSTALL_REQUESTED");

        UpdateUserDecisionRequest confirmRequest = new UpdateUserDecisionRequest(
            "CONFIRM_INSTALLATION",
            false,
            false,
            "1.1.0",
            "1.1.0",
            "1.1.0",
            "same-idempotency-key-777",
            true,
            null
        );

        AutoUpdateDecisionResult firstResult = service.confirmInstallation(confirmRequest);
        assertTrue(firstResult.accepted());
        int historyCountAfterFirst = service.readHistory().size();

        // Second call with same idempotency key
        AutoUpdateDecisionResult secondResult = service.confirmInstallation(confirmRequest);
        assertTrue(secondResult.accepted());
        assertTrue(secondResult.message().contains("idempotente"));

        // Must not duplicate history entries
        int historyCountAfterSecond = service.readHistory().size();
        assertEquals(historyCountAfterFirst, historyCountAfterSecond, "Duplicate confirmation must be idempotent without history explosion!");
    }

    @Test
    void duplicateIdempotencyKeyForFailedConfirmationIsIdempotent() throws Exception {
        seedStagedState("1.0.0", "1.1.0", "INSTALL_REQUESTED", "fail-key-888");

        UpdateUserDecisionRequest failRequest = new UpdateUserDecisionRequest(
            "CONFIRM_INSTALLATION",
            false,
            false,
            "1.1.0",
            "1.0.0",
            "1.0.0",
            "fail-key-888",
            false,
            "Rollback detected"
        );

        AutoUpdateDecisionResult first = service.confirmInstallation(failRequest);
        assertFalse(first.accepted());
        int count1 = service.readHistory().size();

        AutoUpdateDecisionResult second = service.confirmInstallation(failRequest);
        assertFalse(second.accepted());
        assertTrue(second.message().contains("idempotente"));
        int count2 = service.readHistory().size();
        assertEquals(count1, count2);
    }

    @Test
    void unknownRunningVersionSuspendsConfirmation() throws Exception {
        seedStagedState("1.0.0", "1.1.0", "INSTALL_REQUESTED", "key-unknown-ver");

        UpdateUserDecisionRequest unknownRequest = new UpdateUserDecisionRequest(
            "CONFIRM_INSTALLATION",
            false,
            false,
            "1.1.0",
            null, // runningVersion unknown!
            null,
            "key-unknown-ver",
            null,
            null
        );

        AutoUpdateDecisionResult result = service.confirmInstallation(unknownRequest);

        assertFalse(result.accepted());
        assertEquals("INSTALLATION_NOT_CONFIRMED", result.lifecycleState());

        AutoUpdateStatusView status = service.getStatus();
        assertEquals("1.0.0", status.installedDesktopVersion());
        assertTrue(status.lastError().contains("desconhecida"));
    }

    @Test
    void confirmInstallationWithoutActiveAttemptIsRejected() throws Exception {
        seedStagedState("1.0.0", "1.1.0", "INSTALL_REQUESTED", null); // No active attempt!

        UpdateUserDecisionRequest request = new UpdateUserDecisionRequest(
            "CONFIRM_INSTALLATION",
            false,
            false,
            "1.1.0",
            "1.1.0",
            "1.1.0",
            "attempt-arbitrary",
            true,
            null
        );

        AutoUpdateDecisionResult result = service.confirmInstallation(request);
        assertFalse(result.accepted());
        assertEquals("NO_ACTIVE_ATTEMPT", result.lifecycleState());
        assertTrue(result.message().contains("nenhuma tentativa de instalação está ativa"));
    }

    @Test
    void confirmInstallationWithAttemptMismatchIsRejected() throws Exception {
        seedStagedState("1.0.0", "1.1.0", "INSTALL_REQUESTED", "registered-attempt-XYZ");

        UpdateUserDecisionRequest request = new UpdateUserDecisionRequest(
            "CONFIRM_INSTALLATION",
            false,
            false,
            "1.1.0",
            "1.1.0",
            "1.1.0",
            "unrelated-attempt-ABC",
            true,
            null
        );

        AutoUpdateDecisionResult result = service.confirmInstallation(request);
        assertFalse(result.accepted());
        assertEquals("ATTEMPT_MISMATCH", result.lifecycleState());
        assertTrue(result.message().contains("diverge da tentativa ativa registrada"));
    }

    @Test
    void confirmInstallationWithInvalidLifecycleIsRejected() throws Exception {
        seedStagedState("1.0.0", "1.1.0", "DOWNLOADING", "active-attempt-123");

        UpdateUserDecisionRequest request = new UpdateUserDecisionRequest(
            "CONFIRM_INSTALLATION",
            false,
            false,
            "1.1.0",
            "1.1.0",
            "1.1.0",
            "active-attempt-123",
            true,
            null
        );

        AutoUpdateDecisionResult result = service.confirmInstallation(request);
        assertFalse(result.accepted());
        assertEquals("DOWNLOADING", result.lifecycleState());
        assertTrue(result.message().contains("não autoriza confirmação"));
    }

    @Test
    void confirmInstallationWithoutAttemptIdIsRejected() throws Exception {
        seedStagedState("1.0.0", "1.1.0", "INSTALL_REQUESTED", "active-attempt-456");

        UpdateUserDecisionRequest request = new UpdateUserDecisionRequest(
            "CONFIRM_INSTALLATION",
            false,
            false,
            "1.1.0",
            "1.1.0",
            "1.1.0",
            null,
            null,
            true,
            null
        );

        AutoUpdateDecisionResult result = service.confirmInstallation(request);
        assertFalse(result.accepted());
        assertEquals("REJECTED_NO_ATTEMPT_ID", result.lifecycleState());
        assertTrue(result.message().contains("attemptId obrigatório não foi fornecido"));
    }

    @Test
    void antiDowngradeEnforcedOnManifestEvaluation() {
        ReleaseManifestEvaluationRequest downgrade = new ReleaseManifestEvaluationRequest(
            "0.9.0", // downgrade attempt against 1.0.0
            "STABLE",
            "https://releases.kovian.internal/desktop/kovian-0.9.0.zip",
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            null,
            "dGVzdC1zaWc=",
            "1.0.0",
            "2026-11-v2",
            30,
            List.of(),
            List.of()
        );

        UpdateEvaluationResult result = service.evaluateAndStageRelease(downgrade);

        assertFalse(result.updateReadyToInstall());
        assertEquals("DOWNGRADE_BLOCKED", result.status());
        assertTrue(result.message().contains("anti-downgrade"));
    }

    @Test
    void criticalSessionBlocksInstallation() throws Exception {
        seedStagedState("1.0.0", "1.1.0", "STAGED_READY_TO_INSTALL");

        UpdateUserDecisionRequest busyRequest = new UpdateUserDecisionRequest(
            "INSTALL_NOW",
            true, // Critical operation in progress!
            false,
            "1.1.0",
            null,
            null,
            "key-busy-sess",
            null,
            null
        );

        AutoUpdateDecisionResult result = service.applyUserDecision(busyRequest);

        assertFalse(result.accepted());
        assertFalse(result.restartTriggered());
        assertTrue(result.message().contains("operação crítica"));

        List<UpdateHistoryEntry> history = service.readHistory();
        assertEquals("RESTART_BLOCKED_ACTIVE_SESSION", history.get(0).eventType());
    }

    @Test
    void independentCyclesPolicyExposesCorrectSchemaVersion() {
        AutoUpdateStatusView status = service.getStatus();

        assertTrue(status.databaseSchemaVersion().startsWith("DESCONHECIDO"));
        assertFalse(status.independentCyclesPolicy().desktopUpdaterCanMutateDatabaseDirectly());
        assertEquals("TAURI_V2_SIGNED_UPDATER", status.independentCyclesPolicy().desktopCycle());
        assertEquals("FLYWAY_VERSIONED_EXPAND_AND_CONTRACT", status.independentCyclesPolicy().databaseMigrationCycle());
    }
}
