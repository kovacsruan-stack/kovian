package com.kovian.api.updater;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Domain records and DTOs for the KOVIAN 2.0 Update Center.
 */
public final class UpdateCenterModels {
    private UpdateCenterModels() {}

    public enum ReleaseChannel {
        DEV,
        BETA,
        STABLE
    }

    public enum ReleaseStatus {
        DRAFT,
        BUILDING,
        TESTING,
        READY_FOR_REVIEW,
        APPROVED,
        PUBLISHED,
        SUSPENDED,
        WITHDRAWN,
        ARCHIVED
    }

    public enum InstallationLifecycle {
        IDLE,
        CHECKING,
        UP_TO_DATE,
        UPDATE_AVAILABLE,
        DOWNLOADING,
        DOWNLOAD_COMPLETED,
        STAGED_READY_TO_INSTALL,
        AWAITING_APPROVAL,
        INSTALL_APPROVED,
        INSTALL_POSTPONED,
        INSTALL_REQUESTED,
        INSTALLING,
        MIGRATING,
        HEALTH_CHECKING,
        INSTALLED_SUCCESSFULLY,
        RECOVERY_STARTED,
        RECOVERED,
        FAILED
    }

    public record ReleaseComponentDto(
        UUID id,
        String name,
        String version,
        String artifactUri,
        String sha256,
        long sizeBytes,
        String signature,
        String contentType
    ) {}

    public record ReleaseManifestDto(
        int schemaVersion,
        String product,
        ReleaseHeader release,
        CompatibilitySpec compatibility,
        List<ComponentSpec> components,
        ReleaseNotes releaseNotes,
        @JsonInclude(JsonInclude.Include.NON_NULL)
        String signedPayloadBase64,
        @JsonInclude(JsonInclude.Include.NON_NULL)
        String signature
    ) {
        public ReleaseManifestDto(
            int schemaVersion,
            String product,
            ReleaseHeader release,
            CompatibilitySpec compatibility,
            List<ComponentSpec> components,
            ReleaseNotes releaseNotes,
            String signature
        ) {
            this(schemaVersion, product, release, compatibility, components, releaseNotes, null, signature);
        }
        public record ReleaseHeader(
            String version,
            String channel,
            String status,
            boolean mandatory,
            String publishedAt
        ) {}

        public record CompatibilitySpec(
            String platform,
            String minimumVersion,
            String maximumVersion,
            int minimumSchemaVersion,
            int targetSchemaVersion
        ) {}

        public record ComponentSpec(
            String name,
            String version,
            ArtifactSpec artifact,
            String signature
        ) {}

        public record ArtifactSpec(
            String uri,
            String sha256,
            long size
        ) {}

        public record ReleaseNotes(
            String summary,
            List<String> changes,
            List<String> fixes,
            List<String> knownIssues
        ) {}
    }

    public record CreateReleaseDraftRequest(
        @NotBlank String version,
        @NotNull ReleaseChannel channel,
        int targetSchemaVersion,
        int minSchemaVersion,
        String minClientVersion,
        String maxClientVersion,
        String releaseNotes,
        Map<String, Object> changelogJson,
        boolean mandatory
    ) {}

    public record AttachComponentRequest(
        @NotBlank String name,
        @NotBlank String version,
        @NotBlank String artifactUri,
        @NotBlank String sha256,
        long sizeBytes,
        String signature,
        String contentType
    ) {}

    public record PublishReleaseRequest(
        @NotNull ReleaseChannel channel,
        String platform,
        String signerIdentity,
        Instant validUntil
    ) {}

    public record TauriUpdaterArtifact(
        String version,
        String notes,
        String publishedAt,
        String signature,
        String downloadUri,
        String sha256,
        long sizeBytes
    ) {}
    public record UpdatePolicyDto(
        UUID id,
        UUID tenantId,
        String channel,
        boolean autoDownload,
        boolean requireAdminApproval,
        int checkIntervalSeconds,
        boolean autoRecoveryEnabled,
        int maxPostponeDays
    ) {}

    public record UpdateInstallationRecord(
        UUID id,
        UUID tenantId,
        String clientId,
        String previousVersion,
        String targetVersion,
        String channel,
        String lifecycleState,
        Instant scheduledAt,
        Instant downloadedAt,
        Instant approvedAt,
        String approvedBy,
        Instant installStartedAt,
        Instant completedAt,
        String errorMessage,
        String rollbackReason,
        Map<String, Object> metadata
    ) {}

    public record CreateInstallationRequest(
        UUID tenantId,
        @NotBlank String clientId,
        @NotBlank String previousVersion,
        @NotBlank String targetVersion,
        String channel,
        String lifecycleState,
        Map<String, Object> metadata
    ) {}

    public record RecordLifecycleEventRequest(
        @NotBlank String eventType,
        String correlationId,
        Map<String, Object> payload
    ) {}

    public record UpdateCheckResult(
        boolean updateAvailable,
        String currentVersion,
        String targetVersion,
        String channel,
        ReleaseManifestDto manifest,
        String reason
    ) {}
}
