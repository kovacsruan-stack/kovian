package com.kovian.api.trainer.mcp;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Two-phase write protocol implementation for MFIT Personal MCP mutations.
 *
 * Flow: Solicitação → Validação → Prévia → Aprovação Humana → Confirmação → Verificação do Resultado
 */
public final class MfitTwoPhaseProtocol {

    private MfitTwoPhaseProtocol() {}

    public record PreviewRequest(
        UUID tenantId,
        UUID membershipId,
        UUID customerId,
        MfitMcpOperation operation,
        String idempotencyKey,
        Integer expectedVersion,
        Map<String, Object> payload
    ) {
        public PreviewRequest {
            Objects.requireNonNull(tenantId, "tenantId is required");
            Objects.requireNonNull(operation, "operation is required");
            if (idempotencyKey == null || idempotencyKey.trim().length() < 16) {
                throw new IllegalArgumentException("A valid idempotencyKey of at least 16 characters is required.");
            }
        }
    }

    public record PreviewResponse(
        String operationId,
        String confirmationToken,
        Instant expiresAt,
        boolean requiresConfirmation,
        Integer expectedVersion,
        String diffSummary,
        int retryAfterSeconds,
        boolean needsClarification,
        boolean needsRepreview,
        boolean manualActionRequired,
        String idempotencyKey,
        Map<String, Object> previewDetails
    ) {
        public boolean isExpired() {
            return expiresAt != null && Instant.now().isAfter(expiresAt);
        }
    }

    public record ConfirmationRequest(
        String operationId,
        String confirmationToken,
        String idempotencyKey,
        Integer expectedVersion
    ) {
        public ConfirmationRequest {
            Objects.requireNonNull(operationId, "operationId is required");
            Objects.requireNonNull(confirmationToken, "confirmationToken is required");
            Objects.requireNonNull(idempotencyKey, "idempotencyKey is required");
        }
    }

    public record ConfirmationResult(
        String operationId,
        String status,
        boolean verifiedState,
        String message,
        Instant executedAt,
        Map<String, Object> resultPayload
    ) {}

    public static void validateConfirmationEligibility(
        PreviewResponse preview,
        ConfirmationRequest confirmation
    ) {
        Objects.requireNonNull(preview, "Existing preview record is required.");
        Objects.requireNonNull(confirmation, "Confirmation request is required.");

        if (!preview.operationId().equals(confirmation.operationId())) {
            throw new IllegalArgumentException("Operation ID mismatch between preview and confirmation.");
        }

        if (!preview.confirmationToken().equals(confirmation.confirmationToken())) {
            throw new IllegalArgumentException("Invalid confirmation token provided.");
        }

        if (preview.isExpired()) {
            throw new IllegalStateException("Confirmation token has expired. A new preview must be generated.");
        }

        if (preview.needsRepreview()) {
            throw new IllegalStateException("Operation state has changed on server. Repreview is mandatory before confirmation.");
        }

        if (confirmation.expectedVersion() != null && preview.expectedVersion() != null
            && !confirmation.expectedVersion().equals(preview.expectedVersion())) {
            throw new IllegalStateException("Version conflict: expected version " + preview.expectedVersion()
                + " does not match provided " + confirmation.expectedVersion() + ". Repreview required.");
        }
    }
}
