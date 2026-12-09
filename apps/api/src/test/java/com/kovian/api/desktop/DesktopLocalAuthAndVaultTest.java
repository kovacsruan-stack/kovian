package com.kovian.api.desktop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

class DesktopLocalAuthAndVaultTest {
    private static final String VALID_TOKEN = "desktop-ephemeral-token-1234567890abcdef1234567890";

    @Test
    void authenticatesLoopbackTauriRequestWithValidTokenAndReplayNonce() {
        DesktopLocalAuthService service = new DesktopLocalAuthService(
            true,
            VALID_TOKEN,
            "desktop-owner-ruan",
            "kovacsruan@gmail.com"
        );

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/desktop/runtime/status");
        request.setRemoteAddr("127.0.0.1");
        request.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_TOKEN, VALID_TOKEN);
        request.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_CLIENT, "tauri-v2");
        request.addHeader("Origin", "http://127.0.0.1:3000");
        request.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_TIMESTAMP, String.valueOf(Instant.now().getEpochSecond()));
        request.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_NONCE, "nonce-unique-1234567890");

        JwtAuthenticationToken auth = service.authenticate(request);
        assertNotNull(auth);
        assertEquals("desktop-owner-ruan", auth.getName());
        assertTrue(auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("DESKTOP_LOCAL_OWNER")));
    }

    @Test
    void rejectsNonLoopbackRemoteAddressEvenWithValidToken() {
        DesktopLocalAuthService service = new DesktopLocalAuthService(
            true,
            VALID_TOKEN,
            "desktop-owner-ruan",
            "kovacsruan@gmail.com"
        );

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/desktop/runtime/status");
        request.setRemoteAddr("192.168.1.45");
        request.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_TOKEN, VALID_TOKEN);
        request.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_CLIENT, "tauri-v2");

        assertThrows(AccessDeniedException.class, () -> service.authenticate(request));
    }

    @Test
    void rejectsUntrustedBrowserOriginAndReplayedNonces() {
        DesktopLocalAuthService service = new DesktopLocalAuthService(
            true,
            VALID_TOKEN,
            "desktop-owner-ruan",
            "kovacsruan@gmail.com"
        );

        MockHttpServletRequest badOrigin = new MockHttpServletRequest("POST", "/api/tenants/studio-rk/customers");
        badOrigin.setRemoteAddr("127.0.0.1");
        badOrigin.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_TOKEN, VALID_TOKEN);
        badOrigin.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_CLIENT, "tauri-v2");
        badOrigin.addHeader("Origin", "https://attacker.example.com");

        assertThrows(AccessDeniedException.class, () -> service.authenticate(badOrigin));

        String nowEpoch = String.valueOf(Instant.now().getEpochSecond());
        MockHttpServletRequest first = new MockHttpServletRequest("POST", "/api/tenants/studio-rk/customers");
        first.setRemoteAddr("127.0.0.1");
        first.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_TOKEN, VALID_TOKEN);
        first.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_CLIENT, "tauri-v2");
        first.addHeader("Origin", "http://127.0.0.1:3000");
        first.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_TIMESTAMP, nowEpoch);
        first.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_NONCE, "replay-nonce-abcdef123456");

        assertNotNull(service.authenticate(first));

        MockHttpServletRequest replayed = new MockHttpServletRequest("POST", "/api/tenants/studio-rk/customers");
        replayed.setRemoteAddr("127.0.0.1");
        replayed.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_TOKEN, VALID_TOKEN);
        replayed.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_CLIENT, "tauri-v2");
        replayed.addHeader("Origin", "http://127.0.0.1:3000");
        replayed.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_TIMESTAMP, nowEpoch);
        replayed.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_NONCE, "replay-nonce-abcdef123456");

        assertThrows(AccessDeniedException.class, () -> service.authenticate(replayed));
    }

    @Test
    void rejectsMissingOriginHeader() {
        DesktopLocalAuthService service = new DesktopLocalAuthService(true, VALID_TOKEN, "owner", "owner@example.com");

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/desktop/runtime/status");
        request.setRemoteAddr("127.0.0.1");
        request.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_TOKEN, VALID_TOKEN);
        request.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_CLIENT, "tauri-v2");
        request.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_TIMESTAMP, String.valueOf(Instant.now().getEpochSecond()));
        request.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_NONCE, "valid-nonce-12345678");

        assertThrows(AccessDeniedException.class, () -> service.authenticate(request));
    }

    @Test
    void rejectsMissingOrMalformedTimestampAndReplayWindowViolations() {
        DesktopLocalAuthService service = new DesktopLocalAuthService(true, VALID_TOKEN, "owner", "owner@example.com");

        // Missing timestamp
        MockHttpServletRequest noTimestamp = new MockHttpServletRequest("GET", "/api/desktop/runtime/status");
        noTimestamp.setRemoteAddr("127.0.0.1");
        noTimestamp.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_TOKEN, VALID_TOKEN);
        noTimestamp.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_CLIENT, "tauri-v2");
        noTimestamp.addHeader("Origin", "http://127.0.0.1:3000");
        noTimestamp.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_NONCE, "valid-nonce-12345678");
        assertThrows(AccessDeniedException.class, () -> service.authenticate(noTimestamp));

        // Expired timestamp (61 seconds ago)
        MockHttpServletRequest expired = new MockHttpServletRequest("GET", "/api/desktop/runtime/status");
        expired.setRemoteAddr("127.0.0.1");
        expired.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_TOKEN, VALID_TOKEN);
        expired.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_CLIENT, "tauri-v2");
        expired.addHeader("Origin", "http://127.0.0.1:3000");
        expired.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_TIMESTAMP, String.valueOf(Instant.now().minusSeconds(61).getEpochSecond()));
        expired.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_NONCE, "valid-nonce-12345678");
        assertThrows(AccessDeniedException.class, () -> service.authenticate(expired));

        // Future timestamp (6 seconds ahead)
        MockHttpServletRequest future = new MockHttpServletRequest("GET", "/api/desktop/runtime/status");
        future.setRemoteAddr("127.0.0.1");
        future.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_TOKEN, VALID_TOKEN);
        future.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_CLIENT, "tauri-v2");
        future.addHeader("Origin", "http://127.0.0.1:3000");
        future.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_TIMESTAMP, String.valueOf(Instant.now().plusSeconds(6).getEpochSecond()));
        future.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_NONCE, "valid-nonce-12345678");
        assertThrows(AccessDeniedException.class, () -> service.authenticate(future));
    }

    @Test
    void validatesStrictTimeSkewWindowWithInjectableClock() {
        Instant fixedNow = Instant.parse("2026-11-08T12:00:00Z");
        Clock fixedClock = Clock.fixed(fixedNow, ZoneOffset.UTC);
        DesktopLocalAuthService service = new DesktopLocalAuthService(
            true, VALID_TOKEN, "owner", "owner@example.com", fixedClock
        );

        // 60s in past: accepted
        MockHttpServletRequest past60 = new MockHttpServletRequest("GET", "/api/desktop/runtime/status");
        past60.setRemoteAddr("127.0.0.1");
        past60.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_TOKEN, VALID_TOKEN);
        past60.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_CLIENT, "tauri-v2");
        past60.addHeader("Origin", "http://127.0.0.1:3000");
        past60.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_TIMESTAMP, String.valueOf(fixedNow.minusSeconds(60).getEpochSecond()));
        past60.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_NONCE, "nonce-past-60-sec-ok");
        assertNotNull(service.authenticate(past60));

        // 61s in past: rejected
        MockHttpServletRequest past61 = new MockHttpServletRequest("GET", "/api/desktop/runtime/status");
        past61.setRemoteAddr("127.0.0.1");
        past61.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_TOKEN, VALID_TOKEN);
        past61.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_CLIENT, "tauri-v2");
        past61.addHeader("Origin", "http://127.0.0.1:3000");
        past61.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_TIMESTAMP, String.valueOf(fixedNow.minusSeconds(61).getEpochSecond()));
        past61.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_NONCE, "nonce-past-61-sec-fail");
        assertThrows(AccessDeniedException.class, () -> service.authenticate(past61));

        // 5s in future: accepted
        MockHttpServletRequest future5 = new MockHttpServletRequest("GET", "/api/desktop/runtime/status");
        future5.setRemoteAddr("127.0.0.1");
        future5.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_TOKEN, VALID_TOKEN);
        future5.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_CLIENT, "tauri-v2");
        future5.addHeader("Origin", "http://127.0.0.1:3000");
        future5.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_TIMESTAMP, String.valueOf(fixedNow.plusSeconds(5).getEpochSecond()));
        future5.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_NONCE, "nonce-future-5-sec-ok");
        assertNotNull(service.authenticate(future5));

        // 6s in future: rejected
        MockHttpServletRequest future6 = new MockHttpServletRequest("GET", "/api/desktop/runtime/status");
        future6.setRemoteAddr("127.0.0.1");
        future6.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_TOKEN, VALID_TOKEN);
        future6.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_CLIENT, "tauri-v2");
        future6.addHeader("Origin", "http://127.0.0.1:3000");
        future6.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_TIMESTAMP, String.valueOf(fixedNow.plusSeconds(6).getEpochSecond()));
        future6.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_NONCE, "nonce-future-6-sec-fail");
        assertThrows(AccessDeniedException.class, () -> service.authenticate(future6));
    }

    @Test
    void failsClosedWhenNonceCacheIsSaturatedWithoutClearingValidNonces() {
        Instant fixedNow = Instant.parse("2026-11-08T12:00:00Z");
        Clock fixedClock = Clock.fixed(fixedNow, ZoneOffset.UTC);
        // Small cache limit of 3 nonces
        DesktopLocalAuthService service = new DesktopLocalAuthService(
            true, VALID_TOKEN, "owner", "owner@example.com", fixedClock, 3
        );

        for (int i = 1; i <= 3; i++) {
            MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/desktop/runtime/status");
            req.setRemoteAddr("127.0.0.1");
            req.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_TOKEN, VALID_TOKEN);
            req.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_CLIENT, "tauri-v2");
            req.addHeader("Origin", "http://127.0.0.1:3000");
            req.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_TIMESTAMP, String.valueOf(fixedNow.getEpochSecond()));
            req.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_NONCE, "saturation-nonce-" + i + "-abcdef");
            assertNotNull(service.authenticate(req));
        }

        // 4th request while previous 3 nonces are still valid (unexpired) -> must fail-closed!
        MockHttpServletRequest saturatedReq = new MockHttpServletRequest("GET", "/api/desktop/runtime/status");
        saturatedReq.setRemoteAddr("127.0.0.1");
        saturatedReq.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_TOKEN, VALID_TOKEN);
        saturatedReq.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_CLIENT, "tauri-v2");
        saturatedReq.addHeader("Origin", "http://127.0.0.1:3000");
        saturatedReq.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_TIMESTAMP, String.valueOf(fixedNow.getEpochSecond()));
        saturatedReq.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_NONCE, "saturation-nonce-4-abcdef");
        AccessDeniedException ex = assertThrows(AccessDeniedException.class, () -> service.authenticate(saturatedReq));
        assertTrue(ex.getMessage().contains("anti-replay cache saturated"));

        // Previous 3 nonces must STILL be remembered and rejected if replayed (NEVER cleared)
        for (int i = 1; i <= 3; i++) {
            MockHttpServletRequest replay = new MockHttpServletRequest("GET", "/api/desktop/runtime/status");
            replay.setRemoteAddr("127.0.0.1");
            replay.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_TOKEN, VALID_TOKEN);
            replay.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_CLIENT, "tauri-v2");
            replay.addHeader("Origin", "http://127.0.0.1:3000");
            replay.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_TIMESTAMP, String.valueOf(fixedNow.getEpochSecond()));
            replay.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_NONCE, "saturation-nonce-" + i + "-abcdef");
            AccessDeniedException replayEx = assertThrows(AccessDeniedException.class, () -> service.authenticate(replay));
            assertTrue(replayEx.getMessage().contains("Replayed desktop request nonce rejected") || replayEx.getMessage().contains("saturated"));
        }
    }

    @Test
    void rejectsMissingOrMalformedNonce() {
        DesktopLocalAuthService service = new DesktopLocalAuthService(true, VALID_TOKEN, "owner", "owner@example.com");

        // Missing nonce
        MockHttpServletRequest noNonce = new MockHttpServletRequest("GET", "/api/desktop/runtime/status");
        noNonce.setRemoteAddr("127.0.0.1");
        noNonce.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_TOKEN, VALID_TOKEN);
        noNonce.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_CLIENT, "tauri-v2");
        noNonce.addHeader("Origin", "http://127.0.0.1:3000");
        noNonce.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_TIMESTAMP, String.valueOf(Instant.now().getEpochSecond()));
        assertThrows(AccessDeniedException.class, () -> service.authenticate(noNonce));

        // Too short nonce (< 16 chars)
        MockHttpServletRequest shortNonce = new MockHttpServletRequest("GET", "/api/desktop/runtime/status");
        shortNonce.setRemoteAddr("127.0.0.1");
        shortNonce.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_TOKEN, VALID_TOKEN);
        shortNonce.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_CLIENT, "tauri-v2");
        shortNonce.addHeader("Origin", "http://127.0.0.1:3000");
        shortNonce.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_TIMESTAMP, String.valueOf(Instant.now().getEpochSecond()));
        shortNonce.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_NONCE, "short-123");
        assertThrows(AccessDeniedException.class, () -> service.authenticate(shortNonce));
    }

    @Test
    void disablesDesktopAuthWhenTokenIsBlankOrTooShort() {
        DesktopLocalAuthService service = new DesktopLocalAuthService(true, "short-token", "owner", "owner@example.com");
        assertFalse(service.isEnabled());

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/desktop/runtime/status");
        request.setRemoteAddr("127.0.0.1");
        request.addHeader(DesktopLocalAuthService.HEADER_DESKTOP_TOKEN, "short-token");
        assertNull(service.authenticate(request));
    }

    @Test
    void encryptedVaultStoresRotatesResolvesAndRevokesSecretsWithoutPlaintextOnDisk(@TempDir Path tempDir) throws Exception {
        WindowsDpapiCredentialVault vault = new WindowsDpapiCredentialVault(tempDir.toString(), new ObjectMapper());

        String secretMfit = "mfit_live_secret_token_9876543210_do_not_expose";
        var status1 = vault.storeSecret("MFIT_ACCESS_TOKEN", secretMfit);
        assertTrue(status1.configured());
        assertEquals(1, status1.rotationCount());
        assertTrue(status1.fingerprint().startsWith("sha256:"));

        String rawVaultDisk = Files.readString(tempDir.resolve("credentials.vault.json"));
        assertFalse(rawVaultDisk.contains(secretMfit), "Plaintext secret must never appear on disk");
        assertTrue(rawVaultDisk.contains("ENC:AES256GCM:"));

        assertEquals(secretMfit, vault.resolveSecret("MFIT_ACCESS_TOKEN").orElseThrow());

        // Reload from disk with a fresh vault instance to verify DPAPI master key persistence
        WindowsDpapiCredentialVault reloadedVault = new WindowsDpapiCredentialVault(tempDir.toString(), new ObjectMapper());
        assertEquals(secretMfit, reloadedVault.resolveSecret("MFIT_ACCESS_TOKEN").orElseThrow());
        if (System.getProperty("os.name", "").toLowerCase().contains("win")) {
            assertTrue(reloadedVault.isDpapiProtected(), "Master key must be protected by real Windows DPAPI on Windows");
            assertTrue(Files.exists(tempDir.resolve("master.key.dpapi")));
            assertFalse(Files.exists(tempDir.resolve("master.key.bin")));
        }

        var status2 = reloadedVault.storeSecret("MFIT_ACCESS_TOKEN", "mfit_rotated_token_abcdefghijk12345");
        assertEquals(2, status2.rotationCount());
        assertEquals("mfit_rotated_token_abcdefghijk12345", reloadedVault.resolveSecret("MFIT_ACCESS_TOKEN").orElseThrow());

        assertTrue(reloadedVault.deleteSecret("MFIT_ACCESS_TOKEN"));
        assertTrue(reloadedVault.resolveSecret("MFIT_ACCESS_TOKEN").isEmpty());
    }

    @Test
    void storesAndResolvesDatabasePasswordInVaultWithDpapiProtection(@TempDir Path tempDir) throws Exception {
        WindowsDpapiCredentialVault vault = new WindowsDpapiCredentialVault(tempDir.toString(), new ObjectMapper());
        String dbPass = "StrongLocalPostgresSecret2026!StudioRK";
        var status = vault.storeSecret("DATABASE_PASSWORD", dbPass);
        assertTrue(status.configured());
        assertEquals("DATABASE_PASSWORD", status.slot());
        assertEquals(dbPass, vault.resolveSecret("DATABASE_PASSWORD").orElseThrow());

        String rawVault = Files.readString(tempDir.resolve("credentials.vault.json"));
        assertFalse(rawVault.contains(dbPass), "Plaintext database password must never appear on disk");
    }

    @Test
    void corruptedDpapiMasterKeyFailsClosedWithoutOverwritingOrFallingBackToPlaintext(@TempDir Path tempDir) throws Exception {
        if (!System.getProperty("os.name", "").toLowerCase().contains("win")) {
            return;
        }
        Path dpapiFile = tempDir.resolve("master.key.dpapi");
        Files.writeString(dpapiFile, "CORRUPTED_NOT_VALID_DPAPI_PAYLOAD");

        WindowsDpapiCredentialVault vault = new WindowsDpapiCredentialVault(tempDir.toString(), new ObjectMapper());
        IllegalStateException error = assertThrows(
            IllegalStateException.class,
            () -> vault.storeSecret("MFIT_ACCESS_TOKEN", "mfit_secret_1234567890")
        );
        assertTrue(error.getMessage().contains("Failed to persist encrypted credential"));
        assertEquals("CORRUPTED_NOT_VALID_DPAPI_PAYLOAD", Files.readString(dpapiFile), "Corrupted master.key.dpapi must never be silently overwritten");
        assertFalse(Files.exists(tempDir.resolve("master.key.bin")), "Plaintext fallback must never be created on Windows");
    }

    @Test
    void legacyPlaintextMasterKeyIsMigratedToDpapiAndRemovedOnWindows(@TempDir Path tempDir) throws Exception {
        if (!System.getProperty("os.name", "").toLowerCase().contains("win")) {
            return;
        }
        byte[] legacyKey = new byte[32];
        for (int i = 0; i < 32; i++) {
            legacyKey[i] = (byte) (i + 1);
        }
        Path legacyFile = tempDir.resolve("master.key.bin");
        Files.writeString(legacyFile, java.util.Base64.getEncoder().encodeToString(legacyKey));

        WindowsDpapiCredentialVault vault = new WindowsDpapiCredentialVault(tempDir.toString(), new ObjectMapper());
        vault.storeSecret("MFIT_ACCESS_TOKEN", "mfit_migrated_secret_1234567890");
        assertTrue(vault.isDpapiProtected());
        assertTrue(Files.exists(tempDir.resolve("master.key.dpapi")));
        assertFalse(Files.exists(legacyFile), "Legacy plaintext key file must be removed after DPAPI migration");
    }

    @Test
    void kovianAutoUpdateEnforcesSignaturesCompatibilityAntiDowngradeDeferralAndSafeRecovery(@TempDir Path tempDir) throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        Path vaultDir = tempDir.resolve("vault");
        Path updateDir = tempDir.resolve("updates");
        WindowsDpapiCredentialVault vault = new WindowsDpapiCredentialVault(vaultDir.toString(), mapper);

        // Generate an ephemeral in-memory Ed25519 test keypair (never stored in repo)
        java.security.KeyPairGenerator kpg = java.security.KeyPairGenerator.getInstance("Ed25519");
        java.security.KeyPair kp = kpg.generateKeyPair();
        String pubKeyBase64 = java.util.Base64.getEncoder().encodeToString(kp.getPublic().getEncoded());

        // 1. Fail-closed when signing public key is unconfigured
        KovianAutoUpdateService unconfiguredUpdater = new KovianAutoUpdateService(
            vault, mapper, updateDir.toString(), "", "https://releases.kovian.internal/desktop/latest.json"
        );
        String validSha = "a1b2c3d4e5f60718293a4b5c6d7e8f90a1b2c3d4e5f60718293a4b5c6d7e8f90";
        String artifactUrl = "https://releases.kovian.internal/desktop/kovian-1.2.0-x64.msi";
        var unconfiguredRes = unconfiguredUpdater.evaluateAndStageRelease(
            new KovianAutoUpdateService.ReleaseManifestEvaluationRequest(
                "1.2.0", "STABLE", artifactUrl, validSha, validSha, "dummysig",
                "1.0.0", "2026-11-v2", 30, java.util.List.of("Auto update"), java.util.List.of("Fixes")
            )
        );
        assertFalse(unconfiguredRes.updateReadyToInstall());
        assertEquals("SIGNING_KEY_UNCONFIGURED", unconfiguredRes.status());

        // Provision public key in encrypted vault
        vault.storeSecret("UPDATER_PUBLIC_KEY", pubKeyBase64);
        KovianAutoUpdateService updater = new KovianAutoUpdateService(
            vault, mapper, updateDir.toString(), "", "https://releases.kovian.internal/desktop/latest.json"
        );
        updater.setMockDatabaseSchemaVersion(30);
        assertTrue(updater.getStatus().signingPublicKeyConfigured());
        assertFalse(updater.getStatus().independentCyclesPolicy().desktopUpdaterCanMutateDatabaseDirectly());

        // 2. Reject non-HTTPS artifact URL
        var httpRes = updater.evaluateAndStageRelease(
            new KovianAutoUpdateService.ReleaseManifestEvaluationRequest(
                "1.2.0", "STABLE", "http://insecure.kovian.internal/kovian.msi", validSha, validSha, "sig",
                "1.0.0", "2026-11-v2", 30, java.util.List.of(), java.util.List.of()
            )
        );
        assertEquals("HTTPS_REQUIRED", httpRes.status());

        // 3. Anti-downgrade protection (0.9.5 < 1.0.1)
        var downgradeRes = updater.evaluateAndStageRelease(
            new KovianAutoUpdateService.ReleaseManifestEvaluationRequest(
                "0.9.5", "STABLE", artifactUrl, validSha, validSha, "sig",
                "1.0.0", "2026-11-v2", 30, java.util.List.of(), java.util.List.of()
            )
        );
        assertEquals("DOWNGRADE_BLOCKED", downgradeRes.status());

        // 4. Up-to-date check (1.0.1 == 1.0.1)
        var upToDateRes = updater.evaluateAndStageRelease(
            new KovianAutoUpdateService.ReleaseManifestEvaluationRequest(
                "1.0.1", "STABLE", artifactUrl, validSha, validSha, "sig",
                "1.0.0", "2026-11-v2", 30, java.util.List.of(), java.util.List.of()
            )
        );
        assertEquals("UP_TO_DATE", upToDateRes.status());

        // 5. Incompatible version blocked only after a valid signature is verified.
        String incompatiblePayload = KovianAutoUpdateService.buildCanonicalSignedPayload(
            "1.2.0", "STABLE", validSha, artifactUrl
        );
        java.security.Signature incompatibleSigner = java.security.Signature.getInstance("Ed25519");
        incompatibleSigner.initSign(kp.getPrivate());
        incompatibleSigner.update(incompatiblePayload.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        String incompatibleSignature = java.util.Base64.getEncoder().encodeToString(incompatibleSigner.sign());
        var incompatibleRes = updater.evaluateAndStageRelease(
            new KovianAutoUpdateService.ReleaseManifestEvaluationRequest(
                "1.2.0", "STABLE", artifactUrl, validSha, validSha, incompatibleSignature,
                "1.0.0", "2026-11-v2", 35, java.util.List.of(), java.util.List.of()
            )
        );
        assertEquals("INCOMPATIBLE_VERSION", incompatibleRes.status());
        assertFalse(incompatibleRes.compatible());

        // 6. Tampered file detected (downloaded SHA-256 != expected SHA-256)
        String tamperedSha = "ffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffff";
        var tamperedRes = updater.evaluateAndStageRelease(
            new KovianAutoUpdateService.ReleaseManifestEvaluationRequest(
                "1.2.0", "STABLE", artifactUrl, validSha, tamperedSha, "sig",
                "1.0.0", "2026-11-v2", 30, java.util.List.of(), java.util.List.of()
            )
        );
        assertEquals("ARTIFACT_TAMPERED", tamperedRes.status());

        // 7. Invalid cryptographic signature rejected
        var badSigRes = updater.evaluateAndStageRelease(
            new KovianAutoUpdateService.ReleaseManifestEvaluationRequest(
                "1.2.0", "STABLE", artifactUrl, validSha, validSha,
                java.util.Base64.getEncoder().encodeToString(new byte[64]),
                "1.0.0", "2026-11-v2", 30, java.util.List.of(), java.util.List.of()
            )
        );
        assertEquals("SIGNATURE_INVALID", badSigRes.status());

        // 8. Valid signed release staged in BETA channel
        updater.switchChannel("BETA");
        assertEquals("BETA", updater.getStatus().channel());
        String canonicalPayload = KovianAutoUpdateService.buildCanonicalSignedPayload("1.2.0", "BETA", validSha, artifactUrl);
        java.security.Signature signer = java.security.Signature.getInstance("Ed25519");
        signer.initSign(kp.getPrivate());
        signer.update(canonicalPayload.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        String validSigBase64 = java.util.Base64.getEncoder().encodeToString(signer.sign());

        var stagedRes = updater.evaluateAndStageRelease(
            new KovianAutoUpdateService.ReleaseManifestEvaluationRequest(
                "1.2.0", "BETA", artifactUrl, validSha, validSha, validSigBase64,
                "1.0.0", "2026-11-v2", 30,
                java.util.List.of("Módulo KOVIAN Auto Update assinado"),
                java.util.List.of("Hardening DPAPI e Outbox")
            )
        );
        assertTrue(stagedRes.updateReadyToInstall());
        assertEquals("STAGED_READY_TO_INSTALL", stagedRes.status());
        assertTrue(stagedRes.signatureVerified());

        // 9. Defer update ("Atualizar depois")
        var deferRes = updater.applyUserDecision(new KovianAutoUpdateService.UpdateUserDecisionRequest("INSTALL_LATER", false, false));
        assertTrue(deferRes.accepted());
        assertEquals("DEFERRED_BY_USER", deferRes.lifecycleState());
        assertNotNull(updater.getStatus().postponedUntil());

        // 10. Active critical session blocks immediate restart
        var blockedRestart = updater.applyUserDecision(new KovianAutoUpdateService.UpdateUserDecisionRequest("INSTALL_NOW", true, false));
        assertFalse(blockedRestart.accepted());
        assertFalse(blockedRestart.restartTriggered());
        assertEquals("1.0.1", updater.getStatus().installedDesktopVersion());

        // 11. Security validation: simulation of installer failure is strictly blocked in production mode
        assertThrows(IllegalArgumentException.class, () ->
            updater.applyUserDecision(new KovianAutoUpdateService.UpdateUserDecisionRequest("INSTALL_NOW", false, true))
        );

        // Simulation allowed only when explicitly scoped in test harness
        String prevSimProp = System.getProperty("kovian.updater.enable-test-simulations");
        try {
            System.setProperty("kovian.updater.enable-test-simulations", "true");
            var failedInstall = updater.applyUserDecision(new KovianAutoUpdateService.UpdateUserDecisionRequest("INSTALL_NOW", false, true));
            assertFalse(failedInstall.accepted());
            assertEquals("INSTALL_FAILED", failedInstall.lifecycleState());
            assertEquals("1.0.1", updater.getStatus().installedDesktopVersion());
        } finally {
            if (prevSimProp == null) {
                System.clearProperty("kovian.updater.enable-test-simulations");
            } else {
                System.setProperty("kovian.updater.enable-test-simulations", prevSimProp);
            }
        }

        // Interrupt download cleans up .partial files and transitions to DOWNLOAD_INTERRUPTED
        var interrupted = updater.applyUserDecision(new KovianAutoUpdateService.UpdateUserDecisionRequest("INTERRUPT_DOWNLOAD", false, false));
        assertEquals("DOWNLOAD_INTERRUPTED", interrupted.lifecycleState());

        // Recover safe state, re-stage, and complete installation to 1.2.0
        var recovered = updater.applyUserDecision(new KovianAutoUpdateService.UpdateUserDecisionRequest("RECOVER_FAILED_UPDATE", false, false));
        assertEquals("IDLE_READY", recovered.lifecycleState());

        updater.evaluateAndStageRelease(
            new KovianAutoUpdateService.ReleaseManifestEvaluationRequest(
                "1.2.0", "BETA", artifactUrl, validSha, validSha, validSigBase64,
                "1.0.0", "2026-11-v2", 30, java.util.List.of("Release 1.2.0"), java.util.List.of()
            )
        );
        String testAttemptId = "att-homolog-120";
        var installRequested = updater.applyUserDecision(new KovianAutoUpdateService.UpdateUserDecisionRequest(
            "INSTALL_NOW", false, false, "1.2.0", null, null, "idemp-homolog-120", testAttemptId, null, null
        ));
        assertTrue(installRequested.accepted());
        assertEquals("INSTALL_REQUESTED", installRequested.lifecycleState());
        assertEquals("1.0.1", updater.getStatus().installedDesktopVersion(), "installedVersion must not advance before post-restart confirmation!");

        // Confirm installation with matching attemptId and running version
        var confirmed = updater.confirmInstallation(new KovianAutoUpdateService.UpdateUserDecisionRequest(
            "CONFIRM_INSTALLATION", false, false, "1.2.0", "1.2.0", "1.2.0", "confirm-homolog-120", testAttemptId, true, null
        ));
        assertTrue(confirmed.accepted());
        assertEquals("UP_TO_DATE", confirmed.lifecycleState());
        assertEquals("1.2.0", updater.getStatus().installedDesktopVersion());
        assertFalse(updater.readHistory().isEmpty());

        // 12. Homologation Version A (1.0.1) -> Version B (1.2.0) restart & data preservation check:
        // Store a Studio RK operational secret before/during upgrade and reload fresh instances after restart
        vault.storeSecret("MFIT_ACCESS_TOKEN", "studio_rk_mfit_preserved_across_upgrade_120");
        WindowsDpapiCredentialVault postRestartVault = new WindowsDpapiCredentialVault(vaultDir.toString(), mapper);
        KovianAutoUpdateService postRestartUpdater = new KovianAutoUpdateService(
            postRestartVault, mapper, updateDir.toString(), "", "https://releases.kovian.internal/desktop/latest.json"
        );
        assertEquals("1.2.0", postRestartUpdater.getStatus().installedDesktopVersion(), "Version B (1.2.0) must persist across restart");
        assertEquals("UP_TO_DATE", postRestartUpdater.getStatus().lifecycleState());
        assertEquals(
            "studio_rk_mfit_preserved_across_upgrade_120",
            postRestartVault.resolveSecret("MFIT_ACCESS_TOKEN").orElseThrow(),
            "Local DPAPI vault secrets must be preserved intact across Version A -> Version B upgrade"
        );
        assertFalse(postRestartUpdater.readHistory().isEmpty(), "Updater history must be preserved across restart");

        // Re-evaluating 1.2.0 after upgrade returns UP_TO_DATE, and 1.1.0 returns DOWNGRADE_BLOCKED
        var postUpgradeSame = postRestartUpdater.evaluateAndStageRelease(
            new KovianAutoUpdateService.ReleaseManifestEvaluationRequest(
                "1.2.0", "BETA", artifactUrl, validSha, validSha, validSigBase64,
                "1.0.0", "2026-11-v2", 30, java.util.List.of("Release 1.2.0"), java.util.List.of()
            )
        );
        assertEquals("UP_TO_DATE", postUpgradeSame.status());

        var postUpgradeDowngrade = postRestartUpdater.evaluateAndStageRelease(
            new KovianAutoUpdateService.ReleaseManifestEvaluationRequest(
                "1.1.0", "BETA", artifactUrl, validSha, validSha, validSigBase64,
                "1.0.0", "2026-11-v2", 30, java.util.List.of("Old release 1.1.0"), java.util.List.of()
            )
        );
        assertEquals("DOWNGRADE_BLOCKED", postUpgradeDowngrade.status());
    }

    @Test
    void databasePasswordDpapiFileIsStoredResolvedAndInjectedIntoEnvironment(@TempDir Path tempDir) throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        WindowsDpapiCredentialVault vault = new WindowsDpapiCredentialVault(tempDir.toString(), mapper);

        String testPassword = "super-secret-dpapi-database-password-32bytes-1234";
        vault.storeDatabasePasswordFile(testPassword);
        String runtimePassword = "restricted-runtime-password-32bytes-987654321";
        vault.storeDatabaseAppPasswordFile(runtimePassword);

        // Verify database_password.dpapi file exists and does NOT contain plaintext
        Path dpapiFile = tempDir.resolve("database_password.dpapi");
        assertTrue(Files.exists(dpapiFile));
        byte[] rawBytes = Files.readAllBytes(dpapiFile);
        assertFalse(new String(rawBytes).contains(testPassword), "DPAPI file must never contain plaintext password");

        // Verify direct resolve
        Optional<String> resolved = vault.resolveDatabasePasswordFile();
        assertTrue(resolved.isPresent());
        assertEquals(testPassword, resolved.get());

        // Verify DesktopVaultEnvironmentPostProcessor resolves it into DataSource & Flyway
        org.springframework.mock.env.MockEnvironment mockEnv = new org.springframework.mock.env.MockEnvironment();
        mockEnv.setActiveProfiles("desktop");
        mockEnv.setProperty("kovian.desktop.vault.directory", tempDir.toString());

        DesktopVaultEnvironmentPostProcessor postProcessor = new DesktopVaultEnvironmentPostProcessor();
        postProcessor.postProcessEnvironment(mockEnv, null);

        assertEquals(runtimePassword, mockEnv.getProperty("spring.datasource.password"));
        assertEquals(testPassword, mockEnv.getProperty("spring.flyway.password"));
        assertEquals(testPassword, mockEnv.getProperty("KOVIAN_DATABASE_PASSWORD"));
        assertEquals(runtimePassword, mockEnv.getProperty("KOVIAN_DATABASE_APP_PASSWORD"));
    }
}
