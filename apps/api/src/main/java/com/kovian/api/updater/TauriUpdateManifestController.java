package com.kovian.api.updater;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.kovian.api.updater.UpdateCenterModels.TauriUpdaterArtifact;
import jakarta.servlet.http.HttpServletRequest;
import java.net.InetAddress;
import java.net.URI;
import java.util.Map;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Adapter between the governed KOVIAN Release Manager and Tauri v2's native latest.json contract.
 * Tauri performs the final Minisign verification before installing the downloaded updater archive.
 */
@RestController
@RequestMapping("/api/updates/tauri")
public class TauriUpdateManifestController {
    private static final String TAURI_WINDOWS_TARGET = "windows-x86_64";
    private static final String TAURI_UPDATER_COMPONENT = "tauri-updater";
    private final ReleaseManagerService releaseManager;
    private final ArtifactStorageService storageService;

    public TauriUpdateManifestController(
        ReleaseManagerService releaseManager,
        ArtifactStorageService storageService
    ) {
        this.releaseManager = releaseManager;
        this.storageService = storageService;
    }

    @GetMapping("/{target}/{currentVersion}/latest.json")
    public ResponseEntity<TauriUpdateManifest> latest(
        @PathVariable String target,
        @PathVariable String currentVersion,
        @RequestHeader(name = "X-Kovian-Update-Channel", defaultValue = "BETA") String channel,
        HttpServletRequest request
    ) {
        if (!TAURI_WINDOWS_TARGET.equals(target)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Unsupported updater target.");
        }

        TauriUpdaterArtifact artifact;
        try {
            artifact = releaseManager.findLatestTauriUpdaterArtifact(
                channel,
                "windows-x64",
                currentVersion,
                TAURI_UPDATER_COMPONENT
            ).orElse(null);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage());
        }

        if (artifact == null) {
            return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
        }

        String downloadUrl = resolveAbsoluteDownloadUrl(artifact.downloadUri(), request);
        TauriUpdateManifest manifest = new TauriUpdateManifest(
            artifact.version(),
            artifact.notes(),
            artifact.publishedAt(),
            Map.of(target, new TauriPlatformArtifact(artifact.signature(), downloadUrl))
        );

        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(manifest);
    }

    private String resolveAbsoluteDownloadUrl(String configuredUri, HttpServletRequest request) {
        URI uri = URI.create(configuredUri);
        if (uri.isAbsolute()) {
            boolean https = "https".equalsIgnoreCase(uri.getScheme());
            boolean loopbackHttp = "http".equalsIgnoreCase(uri.getScheme())
                && ("127.0.0.1".equalsIgnoreCase(uri.getHost()) || "localhost".equalsIgnoreCase(uri.getHost()));
            if (!https && !loopbackHttp) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Updater artifact URL must use HTTPS or loopback HTTP.");
            }
            return uri.toASCIIString();
        }

        String publicBaseUrl = storageService.getPublicBaseUrl();
        if (publicBaseUrl != null && !publicBaseUrl.isBlank()) {
            return publicBaseUrl.replaceAll("/+$", "") + configuredUri;
        }

        if (!isLoopback(request.getRemoteAddr())) {
            throw new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "A public HTTPS artifact origin must be configured before remote updater distribution."
            );
        }
        return "http://127.0.0.1:" + request.getLocalPort() + configuredUri;
    }

    private static boolean isLoopback(String address) {
        try {
            return address != null && InetAddress.getByName(address).isLoopbackAddress();
        } catch (Exception ignored) {
            return false;
        }
    }

    public record TauriUpdateManifest(
        String version,
        String notes,
        @JsonProperty("pub_date") String pubDate,
        Map<String, TauriPlatformArtifact> platforms
    ) {}

    public record TauriPlatformArtifact(String signature, String url) {}
}