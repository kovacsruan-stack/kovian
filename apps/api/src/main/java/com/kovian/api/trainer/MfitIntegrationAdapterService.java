package com.kovian.api.trainer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kovian.api.desktop.WindowsDpapiCredentialVault;
import com.kovian.api.trainer.MfitCapabilityCatalog.MfitCapability;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

/**
 * Decoupled adapter and governance ledger for MFIT Personal integration.
 *
 * <p>Enforces the mandatory contract rules:
 * <ul>
 *   <li>ChatGPT MCP session tokens are never reused by the backend;</li>
 *   <li>Every mutating capability must first be registered as a {@code PREVIEWED} operation with an idempotency key;</li>
 *   <li>Human approval is required to transition a previewed operation;</li>
 *   <li>Until official server-to-server MFIT MCP schemas and credentials are provisioned, approved previews are recorded as {@code APPROVED_PENDING_TRANSPORT} without fabricating external execution.</li>
 * </ul>
 */
@Service
public class MfitIntegrationAdapterService {
    private final MfitCapabilityCatalog capabilityCatalog;
    private final WindowsDpapiCredentialVault credentialVault;
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public MfitIntegrationAdapterService(
        MfitCapabilityCatalog capabilityCatalog,
        WindowsDpapiCredentialVault credentialVault,
        JdbcTemplate jdbcTemplate,
        ObjectMapper objectMapper
    ) {
        this.capabilityCatalog = capabilityCatalog;
        this.credentialVault = credentialVault;
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    public boolean hasVaultCredential() {
        return credentialVault != null && credentialVault.resolveSecret("MFIT_ACCESS_TOKEN").isPresent();
    }

    public MfitCapability requireCapability(String capabilityKey) {
        if (!StringUtils.hasText(capabilityKey)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A valid MFIT capability key is required.");
        }
        return capabilityCatalog.list().stream()
            .filter(cap -> cap.key().equals(capabilityKey.trim()))
            .findFirst()
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Unsupported or unverified MFIT capability key: " + capabilityKey
            ));
    }

    public MfitSyncOperationView createPreview(
        UUID tenantId,
        UUID membershipId,
        UUID customerId,
        String capabilityKey,
        String operationSummary,
        Map<String, Object> previewPayload,
        String idempotencyKey
    ) {
        MfitCapability capability = requireCapability(capabilityKey);
        if (!StringUtils.hasText(idempotencyKey) || idempotencyKey.trim().length() < 16 || idempotencyKey.trim().length() > 128) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A valid idempotencyKey (16-128 chars) is required for MFIT operations.");
        }
        String normalizedKey = idempotencyKey.trim();

        Optional<MfitSyncOperationView> existing = findByIdempotencyKey(tenantId, normalizedKey);
        if (existing.isPresent()) {
            return existing.get();
        }

        String payloadJson;
        try {
            payloadJson = objectMapper.writeValueAsString(previewPayload == null ? Map.of() : previewPayload);
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid preview payload JSON.");
        }

        UUID id = UUID.randomUUID();
        Instant now = Instant.now();
        jdbcTemplate.update("""
            INSERT INTO trainer_mfit_sync_operations (
                id, tenant_id, customer_id, capability_key, operation_summary,
                preview_payload, idempotency_key, status, requires_reconciliation,
                created_by_membership_id, created_at, updated_at
            ) VALUES (?, ?, ?, ?, ?, CAST(? AS jsonb), ?, 'PREVIEWED', ?, ?, ?, ?)
            """,
            id,
            tenantId,
            customerId,
            capability.key(),
            operationSummary.trim(),
            payloadJson,
            normalizedKey,
            capability.requiresReconciliation(),
            membershipId,
            Timestamp.from(now),
            Timestamp.from(now)
        );

        return new MfitSyncOperationView(
            id,
            customerId,
            capability.key(),
            operationSummary.trim(),
            "PREVIEWED",
            normalizedKey,
            capability.requiresReconciliation(),
            null,
            now.toString(),
            "Preview registrado localmente. Exige aprovação humana explícita antes de qualquer envio ao provedor externo."
        );
    }

    public MfitSyncOperationView confirmPreviewedOperation(
        UUID tenantId,
        UUID membershipId,
        UUID operationId
    ) {
        List<MfitSyncOperationView> rows = jdbcTemplate.query("""
            SELECT id, customer_id, capability_key, operation_summary, status,
                   idempotency_key, requires_reconciliation, approved_at, created_at
              FROM trainer_mfit_sync_operations
             WHERE tenant_id = ? AND id = ?
             FOR UPDATE
            """,
            (rs, idx) -> new MfitSyncOperationView(
                rs.getObject("id", UUID.class),
                rs.getObject("customer_id", UUID.class),
                rs.getString("capability_key"),
                rs.getString("operation_summary"),
                rs.getString("status"),
                rs.getString("idempotency_key"),
                rs.getBoolean("requires_reconciliation"),
                rs.getTimestamp("approved_at") != null ? rs.getTimestamp("approved_at").toInstant().toString() : null,
                rs.getTimestamp("created_at").toInstant().toString(),
                ""
            ),
            tenantId,
            operationId
        );

        if (rows.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "MFIT preview operation not found in this workspace.");
        }

        MfitSyncOperationView current = rows.get(0);
        if ("CANCELLED".equals(current.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cancelled MFIT preview cannot be confirmed.");
        }
        if ("APPROVED_PENDING_TRANSPORT".equals(current.status())) {
            return new MfitSyncOperationView(
                current.id(),
                current.customerId(),
                current.capabilityKey(),
                current.operationSummary(),
                current.status(),
                current.idempotencyKey(),
                current.requiresReconciliation(),
                current.approvedAt(),
                current.createdAt(),
                "Operação já aprovada anteriormente (idempotente). Aguardando transporte servidor-a-servidor MFIT homologado."
            );
        }

        Instant now = Instant.now();
        jdbcTemplate.update("""
            UPDATE trainer_mfit_sync_operations
               SET status = 'APPROVED_PENDING_TRANSPORT',
                   approved_by_membership_id = ?,
                   approved_at = ?,
                   updated_at = ?
             WHERE tenant_id = ? AND id = ? AND status = 'PREVIEWED'
            """,
            membershipId,
            Timestamp.from(now),
            Timestamp.from(now),
            tenantId,
            operationId
        );

        return new MfitSyncOperationView(
            current.id(),
            current.customerId(),
            current.capabilityKey(),
            current.operationSummary(),
            "APPROVED_PENDING_TRANSPORT",
            current.idempotencyKey(),
            current.requiresReconciliation(),
            now.toString(),
            current.createdAt(),
            "Aprovação humana registrada com sucesso. Nenhuma escrita externa cega foi disparada pois o transporte MCP servidor-a-servidor aguarda homologação."
        );
    }

    public MfitSyncOperationView cancelOperation(UUID tenantId, UUID operationId) {
        int updated = jdbcTemplate.update("""
            UPDATE trainer_mfit_sync_operations
               SET status = 'CANCELLED', updated_at = now()
             WHERE tenant_id = ? AND id = ? AND status IN ('PREVIEWED', 'APPROVED_PENDING_TRANSPORT')
            """,
            tenantId,
            operationId
        );
        if (updated == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Active MFIT preview operation not found.");
        }
        return listOperations(tenantId).stream()
            .filter(op -> op.id().equals(operationId))
            .findFirst()
            .orElseThrow();
    }

    public List<MfitSyncOperationView> listOperations(UUID tenantId) {
        return jdbcTemplate.query("""
            SELECT id, customer_id, capability_key, operation_summary, status,
                   idempotency_key, requires_reconciliation, approved_at, created_at
              FROM trainer_mfit_sync_operations
             WHERE tenant_id = ?
             ORDER BY created_at DESC
             LIMIT 50
            """,
            (rs, idx) -> new MfitSyncOperationView(
                rs.getObject("id", UUID.class),
                rs.getObject("customer_id", UUID.class),
                rs.getString("capability_key"),
                rs.getString("operation_summary"),
                rs.getString("status"),
                rs.getString("idempotency_key"),
                rs.getBoolean("requires_reconciliation"),
                rs.getTimestamp("approved_at") != null ? rs.getTimestamp("approved_at").toInstant().toString() : null,
                rs.getTimestamp("created_at").toInstant().toString(),
                "Governed MFIT operation ledger entry"
            ),
            tenantId
        );
    }

    private Optional<MfitSyncOperationView> findByIdempotencyKey(UUID tenantId, String idempotencyKey) {
        List<MfitSyncOperationView> matches = jdbcTemplate.query("""
            SELECT id, customer_id, capability_key, operation_summary, status,
                   idempotency_key, requires_reconciliation, approved_at, created_at
              FROM trainer_mfit_sync_operations
             WHERE tenant_id = ? AND idempotency_key = ?
             LIMIT 1
            """,
            (rs, idx) -> new MfitSyncOperationView(
                rs.getObject("id", UUID.class),
                rs.getObject("customer_id", UUID.class),
                rs.getString("capability_key"),
                rs.getString("operation_summary"),
                rs.getString("status"),
                rs.getString("idempotency_key"),
                rs.getBoolean("requires_reconciliation"),
                rs.getTimestamp("approved_at") != null ? rs.getTimestamp("approved_at").toInstant().toString() : null,
                rs.getTimestamp("created_at").toInstant().toString(),
                "Replay idempotente retornado sem duplicar preview."
            ),
            tenantId,
            idempotencyKey
        );
        return matches.stream().findFirst();
    }

    public static String classifyDataOrigin(String capabilityKey) {
        if (!StringUtils.hasText(capabilityKey)) {
            return "KOVIAN_ORIGIN";
        }
        String key = capabilityKey.trim();
        if (key.startsWith("clients.search")
            || key.startsWith("clients.profile.read")
            || key.startsWith("clients.coaching-overview.read")
            || key.startsWith("groups.search-read")
            || key.startsWith("exercises.catalog.read")
            || key.startsWith("workouts.list-read")
            || key.startsWith("evaluations.list-read-compare")
            || key.startsWith("mfit.student.list")
            || key.startsWith("mfit.student.profile")
            || key.startsWith("mfit.exercise.library")
            || key.startsWith("mfit.workout.history")
            || key.startsWith("mfit.assessment.history")
            || key.startsWith("mfit.billing.status")
            || key.startsWith("mfit.retention.signals")) {
            return "MFIT_ORIGIN";
        }
        return "KOVIAN_ORIGIN";
    }

    public static String classifyReconciliationState(String status, String errorDetails) {
        if (!StringUtils.hasText(status)) {
            return "PENDING";
        }
        return switch (status.trim().toUpperCase()) {
            case "EXECUTED" -> "SYNCHRONIZED";
            case "PREVIEWED", "APPROVED_PENDING_TRANSPORT" -> "PENDING";
            case "FAILED" -> (errorDetails != null && errorDetails.toLowerCase().contains("conflict"))
                ? "CONFLICT_DETECTED"
                : "REJECTED";
            case "CANCELLED" -> "REJECTED";
            default -> "PENDING";
        };
    }

    public MfitReconciliationEntryView reconcileOperation(
        UUID tenantId,
        UUID membershipId,
        UUID operationId,
        String resolutionAction,
        String resolutionNote
    ) {
        List<MfitSyncOperationView> ops = listOperations(tenantId).stream()
            .filter(op -> op.id().equals(operationId))
            .toList();
        if (ops.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "MFIT operation not found in this workspace.");
        }
        MfitSyncOperationView current = ops.get(0);
        String action = StringUtils.hasText(resolutionAction)
            ? resolutionAction.trim().toUpperCase()
            : "MARK_PENDING";

        String nextDbStatus;
        String nextErrorDetails = null;
        switch (action) {
            case "MARK_CONFLICT" -> {
                nextDbStatus = "FAILED";
                nextErrorDetails = "CONFLICT_DETECTED: " + (StringUtils.hasText(resolutionNote) ? resolutionNote.trim() : "Divergência entre estado local KOVIAN e referência externa MFIT.");
            }
            case "REJECT" -> {
                nextDbStatus = "CANCELLED";
                nextErrorDetails = StringUtils.hasText(resolutionNote) ? resolutionNote.trim() : "Rejeitado pelo operador durante reconciliação.";
            }
            case "APPROVE_PENDING" -> nextDbStatus = "APPROVED_PENDING_TRANSPORT";
            default -> throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Unsupported reconciliation action: " + action + ". Allowed: MARK_CONFLICT, REJECT, APPROVE_PENDING"
            );
        }

        jdbcTemplate.update("""
            UPDATE trainer_mfit_sync_operations
               SET status = ?,
                   operation_summary = COALESCE(?, operation_summary),
                   approved_by_membership_id = COALESCE(approved_by_membership_id, ?),
                   updated_at = now()
             WHERE tenant_id = ? AND id = ?
            """,
            nextDbStatus,
            nextErrorDetails,
            membershipId,
            tenantId,
            operationId
        );

        return new MfitReconciliationEntryView(
            current.id(),
            current.customerId(),
            current.capabilityKey(),
            current.operationSummary(),
            classifyDataOrigin(current.capabilityKey()),
            classifyReconciliationState(nextDbStatus, nextErrorDetails),
            nextDbStatus,
            current.idempotencyKey(),
            nextErrorDetails != null ? nextErrorDetails : "Estado de reconciliação atualizado com sucesso.",
            Instant.now().toString()
        );
    }

    public MfitReconciliationSummaryView getReconciliationSummary(UUID tenantId) {
        List<MfitReconciliationEntryView> entries = jdbcTemplate.query("""
            SELECT id, customer_id, capability_key, operation_summary, status,
                   idempotency_key, updated_at
              FROM trainer_mfit_sync_operations
             WHERE tenant_id = ?
             ORDER BY updated_at DESC
             LIMIT 100
            """,
            (rs, idx) -> {
                String capKey = rs.getString("capability_key");
                String st = rs.getString("status");
                String err = rs.getString("operation_summary");
                return new MfitReconciliationEntryView(
                    rs.getObject("id", UUID.class),
                    rs.getObject("customer_id", UUID.class),
                    capKey,
                    rs.getString("operation_summary"),
                    classifyDataOrigin(capKey),
                    classifyReconciliationState(st, err),
                    st,
                    rs.getString("idempotency_key"),
                    err != null ? err : "Operação governada pelo ledger MFIT/KOVIAN.",
                    rs.getTimestamp("updated_at").toInstant().toString()
                );
            },
            tenantId
        );

        long mfitOriginCount = entries.stream().filter(e -> "MFIT_ORIGIN".equals(e.dataOrigin())).count();
        long kovianOriginCount = entries.stream().filter(e -> "KOVIAN_ORIGIN".equals(e.dataOrigin())).count();
        long synchronizedCount = entries.stream().filter(e -> "SYNCHRONIZED".equals(e.reconciliationState())).count();
        long pendingCount = entries.stream().filter(e -> "PENDING".equals(e.reconciliationState())).count();
        long conflictCount = entries.stream().filter(e -> "CONFLICT_DETECTED".equals(e.reconciliationState())).count();
        long rejectedCount = entries.stream().filter(e -> "REJECTED".equals(e.reconciliationState())).count();

        return new MfitReconciliationSummaryView(
            mfitOriginCount,
            kovianOriginCount,
            synchronizedCount,
            pendingCount,
            conflictCount,
            rejectedCount,
            entries
        );
    }

    public record MfitReconciliationEntryView(
        UUID id,
        UUID customerId,
        String capabilityKey,
        String operationSummary,
        String dataOrigin,
        String reconciliationState,
        String ledgerStatus,
        String idempotencyKey,
        String details,
        String updatedAt
    ) {}

    public record MfitReconciliationSummaryView(
        long mfitOriginCount,
        long kovianOriginCount,
        long synchronizedCount,
        long pendingCount,
        long conflictDetectedCount,
        long rejectedCount,
        List<MfitReconciliationEntryView> entries
    ) {}

    public record MfitSyncOperationView(
        UUID id,
        UUID customerId,
        String capabilityKey,
        String operationSummary,
        String status,
        String idempotencyKey,
        boolean requiresReconciliation,
        String approvedAt,
        String createdAt,
        String message
    ) {}
}
