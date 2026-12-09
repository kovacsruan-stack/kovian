package com.kovian.api.updater;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ArtifactStorageServiceTest {
    @TempDir
    Path tempDir;

    private ArtifactStorageService storage;

    @BeforeEach
    void setUp() {
        storage = new ArtifactStorageService(tempDir.toString(), "");
    }

    @Test
    void acceptsArtifactOnlyWhenSizeAndSha256Match() throws Exception {
        byte[] bytes = "verified-kovian-artifact".getBytes(StandardCharsets.UTF_8);
        Path artifact = tempDir.resolve("kovian-2.0.1.zip");
        Files.write(artifact, bytes);

        String sha256 = ArtifactStorageService.computeSha256(artifact);
        assertDoesNotThrow(() -> storage.verifyLocalArtifact(
            "2.0.1", "desktop", "kovian-2.0.1.zip", sha256, bytes.length
        ));
    }

    @Test
    void rejectsArtifactWithMismatchedSha256() throws Exception {
        Path artifact = tempDir.resolve("artifact.zip");
        Files.writeString(artifact, "actual-content", StandardCharsets.UTF_8);

        assertThrows(SecurityException.class, () -> storage.verifyLocalArtifact(
            "2.0.1", "desktop", "artifact.zip",
            "0000000000000000000000000000000000000000000000000000000000000000",
            Files.size(artifact)
        ));
    }

    @Test
    void rejectsArtifactWithMismatchedSize() throws Exception {
        Path artifact = tempDir.resolve("artifact.zip");
        Files.writeString(artifact, "actual-content", StandardCharsets.UTF_8);
        String sha256 = ArtifactStorageService.computeSha256(artifact);

        assertThrows(IllegalStateException.class, () -> storage.verifyLocalArtifact(
            "2.0.1", "desktop", "artifact.zip", sha256, Files.size(artifact) + 1
        ));
    }

    @Test
    void rejectsPathTraversal() {
        assertThrows(SecurityException.class, () ->
            storage.resolveArtifactFile("2.0.1", "desktop", "../outside.zip")
        );
    }

    @Test
    void resolvesVersionScopedUpdaterArtifactInsideConfiguredRoot() throws Exception {
        byte[] bytes = "signed-updater-package".getBytes(StandardCharsets.UTF_8);
        Path versionDir = Files.createDirectories(tempDir.resolve("1.0.1"));
        Path artifact = versionDir.resolve("tauri-updater");
        Files.write(artifact, bytes);

        String sha256 = ArtifactStorageService.computeSha256(artifact);
        assertDoesNotThrow(() -> storage.verifyLocalArtifact(
            "1.0.1", "tauri-updater", "1.0.1/tauri-updater", sha256, bytes.length
        ));
        org.junit.jupiter.api.Assertions.assertEquals(
            artifact.toAbsolutePath().normalize(),
            storage.resolveArtifactFile("1.0.1", "tauri-updater", "1.0.1/tauri-updater")
        );
    }

    @Test
    void rejectsRemoteArtifactUntilVerifiedAdapterExists() {
        assertThrows(IllegalStateException.class, () -> storage.verifyLocalArtifact(
            "2.0.1", "desktop", "https://example.invalid/artifact.zip",
            "0000000000000000000000000000000000000000000000000000000000000000", 1
        ));
    }
}