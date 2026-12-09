package com.kovian.api.updater;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kovian.api.updater.UpdateCenterModels.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Governed Release Manager for KOVIAN Update Center.
 * Controls version lifecycles (DRAFT -> READY -> PUBLISHED -> SUSPENDED),
 * validates SemVer 2.0.0, target database schema compatibility, artifact integrity, and manifest generation.
 */
@Service
public class ReleaseManagerService {
    private static final Logger log = LoggerFactory.getLogger(ReleaseManagerService.class);

    private static final Pattern SEMVER_REGEX = Pattern.compile(
        "^v?(0|[1-9]\\d*)\\.(0|[1-9]\\d*)\\.(0|[1-9]\\d*)(?:-((?:0|[1-9]\\d*|\\d*[a-zA-Z-][0-9a-zA-Z-]*)(?:\\.(?:0|[1-9]\\d*|\\d*[a-zA-Z-][0-9a-zA-Z-]*))*))?(?:\\+([0-9a-zA-Z-]+(?:\\.[0-9a-zA-Z-]+)*))?$"
    );

    private final JdbcTemplate jdbc;
    private final ObjectMapper objectMapper;
    private final ArtifactStorageService storageService;
    private final UpdateManifestSigner manifestSigner;

    @Autowired
    public ReleaseManagerService(
        JdbcTemplate jdbc,
        ObjectMapper objectMapper,
        ArtifactStorageService storageService,
        UpdateManifestSigner manifestSigner
    ) {
        this.jdbc = jdbc;
        this.objectMapper = objectMapper;
        this.storageService = storageService;
        this.manifestSigner = manifestSigner;
    }

    public ReleaseManagerService(
        JdbcTemplate jdbc,
        ObjectMapper objectMapper,
        ArtifactStorageService storageService
    ) {
        this(jdbc, objectMapper, storageService, new UpdateManifestSigner());
    }
@Transactional
    public UUID createDraft(CreateReleaseDraftRequest request) {
        activateReleaseManagerRole();
        validateSemverString(request.version());

        // Verificar se versão já existe
        List<UUID> existing = jdbc.query(
            "SELECT id FROM software_releases WHERE version = ?",
            (rs, i) -> (UUID) rs.getObject("id"),
            request.version()
        );
        if (!existing.isEmpty()) {
            throw new IllegalArgumentException("Release version " + request.version() + " already exists.");
        }

        UUID releaseId = UUID.randomUUID();
        String changelogStr = "{}";
        try {
            if (request.changelogJson() != null) {
                changelogStr = objectMapper.writeValueAsString(request.changelogJson());
            }
        } catch (JsonProcessingException e) {
            log.warn("Invalid changelog json: {}", e.getMessage());
        }

        jdbc.update("""
            INSERT INTO software_releases (
                id, version, channel, status, mandatory, target_schema_version,
                min_schema_version, min_client_version, max_client_version,
                release_notes, changelog_json, created_at, updated_at
            ) VALUES (?, ?, ?, 'DRAFT', ?, ?, ?, ?, ?, ?, ?::jsonb, now(), now())
            """,
            releaseId,
            request.version(),
            request.channel().name(),
            request.mandatory(),
            request.targetSchemaVersion(),
            request.minSchemaVersion(),
            request.minClientVersion() != null ? request.minClientVersion() : "1.0.0",
            request.maxClientVersion(),
            request.releaseNotes(),
            changelogStr
        );

        log.info("Created release draft {} ({}) with target schema V{}", request.version(), request.channel(), request.targetSchemaVersion());
        return releaseId;
    }

    @Transactional
    public void attachComponent(UUID releaseId, AttachComponentRequest request) {
        activateReleaseManagerRole();
        validateReleaseExists(releaseId);
        String currentStatus = (String) getReleaseMap(releaseId).get("status");
        if (!Set.of("DRAFT", "BUILDING", "TESTING").contains(currentStatus)) {
            throw new IllegalStateException("Release components are immutable after submission for review.");
        }
        storageService.verifyLocalArtifact(
            request.version(),
            request.name(),
            request.artifactUri(),
            request.sha256(),
            request.sizeBytes()
        );

        jdbc.update("""
            INSERT INTO software_release_components (
                id, release_id, name, version, artifact_uri, sha256, size_bytes, signature, content_type, created_at
            ) VALUES (gen_random_uuid(), ?, ?, ?, ?, ?, ?, ?, ?, now())
            ON CONFLICT (release_id, name) DO UPDATE SET
                version = EXCLUDED.version,
                artifact_uri = EXCLUDED.artifact_uri,
                sha256 = EXCLUDED.sha256,
                size_bytes = EXCLUDED.size_bytes,
                signature = EXCLUDED.signature,
                content_type = EXCLUDED.content_type
            """,
            releaseId,
            request.name(),
            request.version(),
            request.artifactUri(),
            request.sha256().toLowerCase(),
            request.sizeBytes(),
            request.signature(),
            request.contentType() != null ? request.contentType() : "application/octet-stream"
        );

        log.info("Attached component {} ({}) to release {}", request.name(), request.version(), releaseId);
    }
    @Transactional
    public void submitForReview(UUID releaseId) {
        activateReleaseManagerRole();
        Map<String, Object> release = getReleaseMap(releaseId);
        String status = (String) release.get("status");
        if (!Set.of("DRAFT", "BUILDING", "TESTING").contains(status)) {
            throw new IllegalStateException("Only DRAFT, BUILDING, or TESTING releases can be submitted for review.");
        }
        if (getReleaseComponents(releaseId).isEmpty()) {
            throw new IllegalStateException("A release must contain at least one verified component before review.");
        }
        jdbc.update(
            "UPDATE software_releases SET status = 'READY_FOR_REVIEW', updated_at = now() WHERE id = ?",
            releaseId
        );
        log.info("Submitted release {} for review.", release.get("version"));
    }

    @Transactional
    public void approveRelease(UUID releaseId, String approver) {
        activateReleaseManagerRole();
        Map<String, Object> release = getReleaseMap(releaseId);
        String status = (String) release.get("status");
        if (!"READY_FOR_REVIEW".equals(status)) {
            throw new IllegalStateException("Only READY_FOR_REVIEW releases can be approved.");
        }
        if (approver == null || approver.isBlank()) {
            throw new IllegalArgumentException("Release approver identity is required.");
        }
        jdbc.update("""
            UPDATE software_releases
               SET status = 'APPROVED',
                   approved_at = now(),
                   approved_by = ?,
                   updated_at = now()
             WHERE id = ?
            """, approver.trim(), releaseId);
        log.info("Approved release {} by {}.", release.get("version"), approver.trim());
    }

    @Transactional
    public ReleaseManifestDto publishRelease(UUID releaseId, PublishReleaseRequest request) {
        activateReleaseManagerRole();
        Map<String, Object> rel = getReleaseMap(releaseId);
        String releaseStatus = (String) rel.get("status");
        if (!"APPROVED".equals(releaseStatus)) {
            throw new IllegalStateException("Only an APPROVED release can be published.");
        }
        String version = (String) rel.get("version");
        int targetSchema = (Integer) rel.get("target_schema_version");
        int minSchema = (Integer) rel.get("min_schema_version");
        String minClient = (String) rel.get("min_client_version");
        String maxClient = (String) rel.get("max_client_version");
        String notes = (String) rel.get("release_notes");
        boolean mandatory = Boolean.TRUE.equals(rel.get("mandatory"));

        List<ReleaseComponentDto> components = getReleaseComponents(releaseId);
        if (components.isEmpty()) {
            throw new IllegalStateException("Cannot publish release without components.");
        }

        String platform = request.platform() != null ? request.platform() : "windows-x64";
        String channel = request.channel().name();

        List<ReleaseManifestDto.ComponentSpec> componentSpecs = new ArrayList<>();
        for (ReleaseComponentDto c : components) {
            String downloadUri = storageService.resolveDownloadUri(version, c.name(), c.artifactUri());
            String canonicalArtifactPayload = "KOVIAN-UPDATE-V1|"
                + version.trim() + "|"
                + channel.trim().toUpperCase(Locale.ROOT) + "|"
                + c.sha256().trim().toLowerCase(Locale.ROOT) + "|"
                + downloadUri.trim();
            String artifactSignature = manifestSigner.sign(canonicalArtifactPayload);
            componentSpecs.add(new ReleaseManifestDto.ComponentSpec(
                c.name(),
                c.version(),
                new ReleaseManifestDto.ArtifactSpec(downloadUri, c.sha256(), c.sizeBytes()),
                artifactSignature
            ));
        }

        ReleaseManifestDto.ReleaseNotes releaseNotesObj = new ReleaseManifestDto.ReleaseNotes(
            notes != null ? notes : "Release " + version,
            List.of("Atualização automática KOVIAN 2.0"),
            List.of(),
            List.of()
        );

        ReleaseManifestDto manifest = new ReleaseManifestDto(
            1,
            "KOVIAN",
            new ReleaseManifestDto.ReleaseHeader(version, channel, "PUBLISHED", mandatory, Instant.now().toString()),
            new ReleaseManifestDto.CompatibilitySpec(platform, minClient, maxClient, minSchema, targetSchema),
            componentSpecs,
            releaseNotesObj,
            null
        );

        // Gera hash e assinatura do manifesto
        String manifestJson;
        try {
            manifestJson = objectMapper.writeValueAsString(manifest);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Error serializing manifest", e);
        }

        String manifestSha256 = sha256Hex(manifestJson.getBytes(StandardCharsets.UTF_8));
        String signature = manifestSigner.sign(manifestJson);

        // Adiciona assinatura ao manifesto
        ReleaseManifestDto signedManifest = new ReleaseManifestDto(
            manifest.schemaVersion(),
            manifest.product(),
            manifest.release(),
            manifest.compatibility(),
            manifest.components(),
            manifest.releaseNotes(),
            Base64.getEncoder().encodeToString(manifestJson.getBytes(StandardCharsets.UTF_8)),
            signature
        );

        String signedManifestJson;
        try {
            signedManifestJson = objectMapper.writeValueAsString(signedManifest);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Error serializing signed manifest", e);
        }

        // Persistir Manifesto
        jdbc.update("""
            INSERT INTO software_release_manifests (
                id, release_id, platform, manifest_json, manifest_sha256, manifest_signature, signed_by, valid_until, created_at
            ) VALUES (gen_random_uuid(), ?, ?, ?::jsonb, ?, ?, ?, ?, now())
            ON CONFLICT (release_id, platform) DO UPDATE SET
                manifest_json = EXCLUDED.manifest_json,
                manifest_sha256 = EXCLUDED.manifest_sha256,
                manifest_signature = EXCLUDED.manifest_signature,
                signed_by = EXCLUDED.signed_by,
                valid_until = EXCLUDED.valid_until
            """,
            releaseId,
            platform,
            signedManifestJson,
            manifestSha256,
            signature,
            request.signerIdentity() != null ? request.signerIdentity() : "KOVIAN-RELEASE-SIGNER",
            java.sql.Timestamp.from(request.validUntil() != null ? request.validUntil() : Instant.now().plusSeconds(86400 * 365))
        );

        // Atualizar status da release para PUBLISHED
        jdbc.update("""
            UPDATE software_releases
               SET status = 'PUBLISHED',
                   channel = ?,
                   published_at = now(),
                   updated_at = now()
             WHERE id = ?
            """,
            channel,
            releaseId
        );

        log.info("Published release {} to channel {} for platform {}", version, channel, platform);
        return signedManifest;
    }

    @Transactional
    public void suspendRelease(UUID releaseId, String reason) {
        activateReleaseManagerRole();
        validateReleaseExists(releaseId);
        jdbc.update("UPDATE software_releases SET status = 'SUSPENDED', updated_at = now() WHERE id = ?", releaseId);
        log.warn("SUSPENDED release {}. Reason: {}", releaseId, reason);
    }

    @Transactional
    public void withdrawRelease(UUID releaseId, String reason) {
        activateReleaseManagerRole();
        validateReleaseExists(releaseId);
        jdbc.update("UPDATE software_releases SET status = 'WITHDRAWN', updated_at = now() WHERE id = ?", releaseId);
        log.warn("WITHDRAWN release {}. Reason: {}", releaseId, reason);
    }

    public Optional<java.nio.file.Path> resolveVerifiedDownloadArtifact(String version, String componentName) {
        if (version == null || version.isBlank() || componentName == null || componentName.isBlank()) {
            return Optional.empty();
        }
        List<Map<String, Object>> rows = Collections.emptyList();
        try {
            rows = jdbc.queryForList("""
                SELECT c.sha256, c.size_bytes, c.artifact_uri
                  FROM software_releases r
                  JOIN software_release_components c ON c.release_id = r.id
                 WHERE r.version = ?
                   AND r.status = 'PUBLISHED'
                   AND c.name = ?
                  LIMIT 1
                """, version, componentName);
        } catch (Exception ex) {
            log.warn("Database lookup failed for download component {}: {}", componentName, ex.getMessage());
        }
        if (rows.isEmpty()) {
            return resolveDiskDownloadArtifact(version, componentName);
        }

        Map<String, Object> component = rows.get(0);
        String sha256 = (String) component.get("sha256");
        long size = ((Number) component.get("size_bytes")).longValue();
        String artifactUri = (String) component.get("artifact_uri");
        storageService.verifyLocalArtifact(version, componentName, artifactUri, sha256, size);
        return Optional.of(storageService.resolveArtifactFile(version, componentName, artifactUri));
    }
    public Optional<TauriUpdaterArtifact> findLatestTauriUpdaterArtifact(
        String channel,
        String platform,
        String installedVersion,
        String componentName
    ) {
        String normalizedChannel = channel == null ? "BETA" : channel.trim().toUpperCase(Locale.ROOT);
        if (!Set.of("BETA", "STABLE").contains(normalizedChannel)) {
            throw new IllegalArgumentException("Unsupported updater channel.");
        }
        if (!"windows-x86_64".equals(platform) && !"windows-x64".equals(platform)) {
            throw new IllegalArgumentException("Unsupported Tauri updater target.");
        }
        validateSemverString(installedVersion);
        if (componentName == null || !componentName.matches("[A-Za-z0-9][A-Za-z0-9._+-]{0,63}")) {
            throw new IllegalArgumentException("Invalid updater component name.");
        }

        List<Map<String, Object>> rows = jdbc.queryForList("""
            SELECT r.version, r.release_notes, r.published_at, r.min_client_version, r.max_client_version,
                   c.name, c.artifact_uri, c.sha256, c.size_bytes, c.signature
              FROM software_releases r
              JOIN software_release_manifests m ON m.release_id = r.id
              JOIN software_release_components c ON c.release_id = r.id
             WHERE r.channel = ?
               AND r.status = 'PUBLISHED'
               AND m.platform = 'windows-x64'
               AND (m.valid_until IS NULL OR m.valid_until > now())
               AND c.name = ?
             ORDER BY r.published_at DESC
            """, normalizedChannel, componentName);

        for (Map<String, Object> row : rows) {
            String version = (String) row.get("version");
            if (compareSemver(version, installedVersion) <= 0) continue;

            String minClient = (String) row.get("min_client_version");
            String maxClient = (String) row.get("max_client_version");
            if (minClient != null && compareSemver(installedVersion, minClient) < 0) continue;
            if (maxClient != null && compareSemver(installedVersion, maxClient) > 0) continue;

            String signature = (String) row.get("signature");
            if (!isTauriMinisignSignature(signature)) {
                log.warn("Skipping updater release {} because component {} has no valid Minisign signature envelope.", version, componentName);
                continue;
            }

            String artifactUri = (String) row.get("artifact_uri");
            String sha256 = (String) row.get("sha256");
            long sizeBytes = ((Number) row.get("size_bytes")).longValue();
            storageService.verifyLocalArtifact(version, componentName, artifactUri, sha256, sizeBytes);

            Object publishedAt = row.get("published_at");
            String notes = (String) row.get("release_notes");
            return Optional.of(new TauriUpdaterArtifact(
                version,
                notes == null || notes.isBlank() ? "KOVIAN Desktop " + version : notes,
                publishedAt == null ? Instant.now().toString() : (publishedAt instanceof java.sql.Timestamp timestamp ? timestamp.toInstant().toString() : publishedAt.toString()),
                signature,
                storageService.resolveDownloadUri(version, componentName, artifactUri),
                sha256,
                sizeBytes
            ));
        }
        return findLatestLocalDiskUpdaterArtifact(installedVersion, componentName);
    }
    private Optional<Path> resolveDiskDownloadArtifact(String version, String componentName) {
        Path root = storageService.getStorageRoot();
        if (root == null || !Files.isDirectory(root)) {
            return Optional.empty();
        }
        Path versionDir = root.resolve(version);
        if (!Files.isDirectory(versionDir)) {
            return Optional.empty();
        }
        Path target = versionDir.resolve(componentName);
        if (Files.isRegularFile(target)) {
            return Optional.of(target);
        }
        try (var s = Files.list(versionDir)) {
            return s.filter(p -> p.getFileName().toString().endsWith(".zip")).findFirst();
        } catch (Exception ex) {
            return Optional.empty();
        }
    }

    private Optional<TauriUpdaterArtifact> findLatestLocalDiskUpdaterArtifact(
        String installedVersion,
        String componentName
    ) {
        Path root = storageService.getStorageRoot();
        if (root == null || !Files.isDirectory(root)) {
            return Optional.empty();
        }

        try (var stream = Files.list(root)) {
            List<Path> versionDirs = stream
                .filter(Files::isDirectory)
                .filter(p -> p.getFileName().toString().matches("^v?\\d+\\.\\d+\\.\\d+(-[0-9A-Za-z.-]+)?$"))
                .sorted((p1, p2) -> compareSemver(p2.getFileName().toString().replaceAll("^v", ""), p1.getFileName().toString().replaceAll("^v", "")))
                .toList();

            for (Path versionDir : versionDirs) {
                String version = versionDir.getFileName().toString().replaceAll("^v", "");
                if (compareSemver(version, installedVersion) <= 0) {
                    continue;
                }

                Path componentFile = versionDir.resolve(componentName);
                if (!Files.isRegularFile(componentFile)) {
                    try (var zipStream = Files.list(versionDir)) {
                        componentFile = zipStream
                            .filter(p -> p.getFileName().toString().endsWith(".zip"))
                            .findFirst()
                            .orElse(null);
                    }
                }
                if (componentFile == null || !Files.isRegularFile(componentFile)) {
                    continue;
                }

                Path sigFile = Paths.get(componentFile.toString() + ".sig");
                if (!Files.isRegularFile(sigFile)) {
                    sigFile = versionDir.resolve(componentName + ".sig");
                }
                if (!Files.isRegularFile(sigFile)) {
                    continue;
                }

                String signature = Files.readString(sigFile).trim();
                if (!isTauriMinisignSignature(signature)) {
                    continue;
                }

                long sizeBytes = Files.size(componentFile);
                String sha256 = sha256Hex(Files.readAllBytes(componentFile));

                return Optional.of(new TauriUpdaterArtifact(
                    version,
                    "KOVIAN Desktop " + version + " (Local Release)",
                    Instant.ofEpochMilli(Files.getLastModifiedTime(componentFile).toMillis()).toString(),
                    signature,
                    "/api/updates/releases/" + version + "/download/" + componentName,
                    sha256,
                    sizeBytes
                ));
            }
        } catch (Exception ex) {
            log.warn("Error discovering local disk updater release: {}", ex.getMessage());
        }
        return Optional.empty();
    }

    private static boolean isTauriMinisignSignature(String signature) {
        if (signature == null || signature.isBlank()) {
            return false;
        }
        String content = signature.trim();
        if (content.startsWith("dW50cnVzdGVk")) {
            try {
                content = new String(java.util.Base64.getDecoder().decode(content), java.nio.charset.StandardCharsets.UTF_8);
            } catch (Exception ignored) {
            }
        }
        return content.contains("signature from tauri secret key") || content.contains("signature from minisign secret key");
    }
    public Optional<ReleaseManifestDto> findLatestCompatibleRelease(String channel, String platform, String installedVersion) {
        if (channel == null || channel.isBlank()) {
            channel = "BETA";
        }
        if (platform == null || platform.isBlank()) {
            platform = "windows-x64";
        }

        List<Map<String, Object>> rows = jdbc.queryForList("""
            SELECT r.id, r.version, r.target_schema_version, r.min_schema_version, r.min_client_version,
                   m.manifest_json
              FROM software_releases r
              JOIN software_release_manifests m ON m.release_id = r.id AND m.platform = ?
             WHERE r.channel = ? AND r.status = 'PUBLISHED'
             ORDER BY r.published_at DESC
            """, platform, channel.toUpperCase());

        for (Map<String, Object> row : rows) {
            String candidateVersion = (String) row.get("version");
            if (installedVersion != null && !installedVersion.isBlank()) {
                int cmp = compareSemver(candidateVersion, installedVersion);
                if (cmp <= 0) {
                    // Candidata não é mais recente que a versão instalada
                    continue;
                }
            }

            // Candidata encontrada
            Object manifestObj = row.get("manifest_json");
            String manifestJson = manifestObj != null ? manifestObj.toString() : null;
            if (manifestJson != null) {
                try {
                    ReleaseManifestDto manifest = objectMapper.readValue(manifestJson, ReleaseManifestDto.class);
                    return Optional.of(manifest);
                } catch (Exception e) {
                    log.error("Failed to parse manifest for version {}: {}", candidateVersion, e.getMessage());
                }
            }
        }

        return Optional.empty();
    }

    public Optional<ReleaseManifestDto> getManifest(String version, String platform) {
        if (platform == null || platform.isBlank()) platform = "windows-x64";
        List<String> manifests = jdbc.query("""
            SELECT m.manifest_json::text
              FROM software_release_manifests m
              JOIN software_releases r ON r.id = m.release_id
             WHERE r.version = ? AND m.platform = ?
            """,
            (rs, i) -> rs.getString(1),
            version, platform
        );

        if (manifests.isEmpty()) {
            return Optional.empty();
        }

        try {
            return Optional.of(objectMapper.readValue(manifests.get(0), ReleaseManifestDto.class));
        } catch (Exception e) {
            log.error("Failed to parse manifest for version {}: {}", version, e.getMessage());
            return Optional.empty();
        }
    }

    public List<ReleaseComponentDto> getReleaseComponents(UUID releaseId) {
        return jdbc.query("""
            SELECT id, name, version, artifact_uri, sha256, size_bytes, signature, content_type
              FROM software_release_components
             WHERE release_id = ?
             ORDER BY name
            """,
            (rs, i) -> new ReleaseComponentDto(
                (UUID) rs.getObject("id"),
                rs.getString("name"),
                rs.getString("version"),
                rs.getString("artifact_uri"),
                rs.getString("sha256"),
                rs.getLong("size_bytes"),
                rs.getString("signature"),
                rs.getString("content_type")
            ),
            releaseId
        );
    }

    public static int compareSemver(String a, String b) {
        if (a == null || b == null) return 0;
        Matcher ma = SEMVER_REGEX.matcher(a.trim());
        Matcher mb = SEMVER_REGEX.matcher(b.trim());
        if (!ma.matches() || !mb.matches()) {
            return a.compareTo(b);
        }

        int majorA = Integer.parseInt(ma.group(1));
        int majorB = Integer.parseInt(mb.group(1));
        if (majorA != majorB) return Integer.compare(majorA, majorB);

        int minorA = Integer.parseInt(ma.group(2));
        int minorB = Integer.parseInt(mb.group(2));
        if (minorA != minorB) return Integer.compare(minorA, minorB);

        int patchA = Integer.parseInt(ma.group(3));
        int patchB = Integer.parseInt(mb.group(3));
        if (patchA != patchB) return Integer.compare(patchA, patchB);

        String preA = ma.group(4);
        String preB = mb.group(4);

        if (preA == null && preB == null) return 0;
        if (preA == null) return 1; // normal release > prerelease
        if (preB == null) return -1;

        return preA.compareTo(preB);
    }

    private void validateSemverString(String version) {
        if (version == null || !SEMVER_REGEX.matcher(version.trim()).matches()) {
            throw new IllegalArgumentException("Version '" + version + "' does not follow strict SemVer 2.0.0");
        }
    }

    private void activateReleaseManagerRole() {
        String sessionRole = jdbc.queryForObject("SELECT current_user", String.class);
        if (!"kovian_app".equals(sessionRole)) {
            // Integration/bootstrap sessions may connect as the migrator and inherit
            // kovian_app. Normalize first so role activation follows the same path
            // as the production desktop runtime connection.
            jdbc.execute("SET LOCAL ROLE kovian_app");
            sessionRole = jdbc.queryForObject("SELECT current_user", String.class);
        }
        if (!"kovian_app".equals(sessionRole)) {
            throw new IllegalStateException(
                "Release operation requires kovian_app as the session role; active database role is " + sessionRole
            );
        }

        jdbc.execute("SET LOCAL ROLE kovian_release_manager");
        String effectiveRole = jdbc.queryForObject("SELECT current_user", String.class);
        if (!"kovian_release_manager".equals(effectiveRole)) {
            throw new IllegalStateException(
                "Release operation requires kovian_release_manager; active database role is " + effectiveRole
            );
        }
    }
    private void validateReleaseExists(UUID releaseId) {
        Integer count = jdbc.queryForObject("SELECT count(*) FROM software_releases WHERE id = ?", Integer.class, releaseId);
        if (count == null || count == 0) {
            throw new IllegalArgumentException("Release with ID " + releaseId + " not found.");
        }
    }

    private Map<String, Object> getReleaseMap(UUID releaseId) {
        return jdbc.queryForMap("SELECT * FROM software_releases WHERE id = ?", releaseId);
    }

    private static String sha256Hex(byte[] data) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(data);
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) sb.append('0');
                sb.append(hex);
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
