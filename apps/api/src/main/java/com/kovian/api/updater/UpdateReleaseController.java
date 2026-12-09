package com.kovian.api.updater;

import com.kovian.api.updater.UpdateCenterModels.*;
import jakarta.validation.Valid;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/**
 * Public and Client REST Controller for KOVIAN Update Center.
 * Handles update queries, manifest delivery, artifact streaming, and installation lifecycle tracking.
 */
@RestController
@RequestMapping("/api/updates")
public class UpdateReleaseController {
    private static final Logger log = LoggerFactory.getLogger(UpdateReleaseController.class);

    private final ReleaseManagerService releaseManager;
    private final UpdateInstallationService installationService;
    private final ArtifactStorageService storageService;

    @Autowired
    public UpdateReleaseController(
        ReleaseManagerService releaseManager,
        UpdateInstallationService installationService,
        ArtifactStorageService storageService
    ) {
        this.releaseManager = releaseManager;
        this.installationService = installationService;
        this.storageService = storageService;
    }

    /**
     * Checks if an update is available for the given channel, platform, and installed version.
     * Custom KOVIAN Update Center contract for authenticated clients.
     * The native Tauri updater consumes its separate Tauri-compatible latest.json endpoint.
     * - Returns 200 OK with the authenticated KOVIAN manifest if update is available.
     * - Returns 204 No Content if already up to date.
     */
    @GetMapping("/check")
    public ResponseEntity<ReleaseManifestDto> checkForUpdate(
        @RequestParam(defaultValue = "BETA") String channel,
        @RequestParam(required = false, defaultValue = "1.0.0") String installedVersion,
        @RequestParam(defaultValue = "windows-x64") String platform
    ) {
        log.info("Update check request: channel={} platform={} installedVersion={}", channel, platform, installedVersion);
        Optional<ReleaseManifestDto> manifestOpt = releaseManager.findLatestCompatibleRelease(channel, platform, installedVersion);

        if (manifestOpt.isPresent()) {
            return ResponseEntity.ok(manifestOpt.get());
        } else {
            return ResponseEntity.noContent().build();
        }
    }

    /**
     * Retrieves the authenticated release manifest for a specific version.
     */
    @GetMapping("/releases/{version}/manifest")
    public ResponseEntity<ReleaseManifestDto> getManifest(
        @PathVariable String version,
        @RequestParam(defaultValue = "windows-x64") String platform
    ) {
        return releaseManager.getManifest(version, platform)
            .map(ResponseEntity::ok)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Manifest not found for version " + version));
    }

    /**
     * Streams an artifact component directly or serves download.
     */
    @GetMapping("/releases/{version}/download/{componentName}")
    public ResponseEntity<Resource> downloadArtifact(
        @PathVariable String version,
        @PathVariable String componentName
    ) {
        Path artifactPath = releaseManager.resolveVerifiedDownloadArtifact(version, componentName)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Published artifact not found."));
        if (!Files.exists(artifactPath)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Artifact not found for " + componentName + " v" + version);
        }

        Resource resource = new FileSystemResource(artifactPath);
        String contentType = "application/octet-stream";
        try {
            String probe = Files.probeContentType(artifactPath);
            if (probe != null) contentType = probe;
        } catch (IOException ignored) {}

        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + artifactPath.getFileName().toString() + "\"")
            .contentType(MediaType.parseMediaType(contentType))
            .body(resource);
    }

    /**
     * Retrieves the effective update policy.
     */
    @GetMapping("/policies")
    public UpdatePolicyDto getPolicy(@RequestParam UUID tenantId) {
        return installationService.getEffectivePolicy(tenantId);
    }

    /**
     * Registers a new update installation attempt.
     */
    @PostMapping("/installations")
    @ResponseStatus(HttpStatus.CREATED)
    public UUID registerInstallation(@Valid @RequestBody CreateInstallationRequest request) {
        return installationService.registerInstallationAttempt(request);
    }

    /**
     * Records a lifecycle event for an installation attempt.
     */
    @PostMapping("/installations/{id}/events")
    @ResponseStatus(HttpStatus.CREATED)
    public void recordEvent(
        @PathVariable UUID id,
        @RequestParam UUID tenantId,
        @Valid @RequestBody RecordLifecycleEventRequest request
    ) {
        installationService.recordEvent(id, tenantId, request.eventType(), request.correlationId(), request.payload());
    }

    /**
     * Lists installation history.
     */
    @GetMapping("/history")
    public List<UpdateInstallationRecord> listHistory(
        @RequestParam UUID tenantId,
        @RequestParam(defaultValue = "20") int limit,
        @RequestParam(defaultValue = "0") int offset
    ) {
        return installationService.listHistory(tenantId, limit, offset);
    }
}
