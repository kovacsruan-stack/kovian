package com.kovian.api.trainer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.kovian.api.desktop.WindowsDpapiCredentialVault;
import com.kovian.api.mcp.McpConnectionManager;
import com.kovian.api.mcp.McpConnectionStatus;
import com.kovian.api.mcp.McpServerConnectionRecord;
import com.kovian.api.trainer.MfitCapabilityCatalog.MfitCapability;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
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
    private final McpConnectionManager mcpConnectionManager;

    public MfitIntegrationAdapterService(
        MfitCapabilityCatalog capabilityCatalog,
        WindowsDpapiCredentialVault credentialVault,
        JdbcTemplate jdbcTemplate,
        ObjectMapper objectMapper
    ) {
        this(capabilityCatalog, credentialVault, jdbcTemplate, objectMapper, null);
    }

    @Autowired
    public MfitIntegrationAdapterService(
        MfitCapabilityCatalog capabilityCatalog,
        WindowsDpapiCredentialVault credentialVault,
        JdbcTemplate jdbcTemplate,
        ObjectMapper objectMapper,
        McpConnectionManager mcpConnectionManager
    ) {
        this.capabilityCatalog = capabilityCatalog;
        this.credentialVault = credentialVault;
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
        this.mcpConnectionManager = mcpConnectionManager;
    }

    public MfitConnectionStatusView getConnectionStatus(UUID tenantId) {
        if (mcpConnectionManager == null) {
            return new MfitConnectionStatusView(
                "NOT_CONNECTED",
                "MCP_UNVERIFIED_TRANSPORT",
                "mcp.mfitpersonal.com.br",
                "PENDING_SERVER_AUTHORIZATION_AND_SCHEMA_VALIDATION",
                "O adaptador MCP ainda não está disponível neste contexto."
            );
        }

        McpServerConnectionRecord connection = mcpConnectionManager.listConnections(tenantId).stream()
            .filter(item -> McpConnectionManager.MFIT_SERVER_URL.equalsIgnoreCase(item.serverUrl()))
            .findFirst()
            .orElse(null);
        if (connection == null) {
            return new MfitConnectionStatusView(
                "NOT_CONNECTED",
                "MCP_UNCONFIGURED",
                "mcp.mfitpersonal.com.br",
                "CONNECTION_NOT_REGISTERED",
                "A conexão oficial MFIT ainda não foi provisionada para este workspace."
            );
        }

        boolean tokenStored = credentialVault != null
            && credentialVault.resolveSecret("MCP_TOKEN_" + connection.id()).isPresent();
        boolean connected = connection.connectionStatus() == McpConnectionStatus.CONNECTED && tokenStored;
        String status = connected ? "CONNECTED" : connection.connectionStatus().name();
        String adapterStatus = connected
            ? "MCP_AUTHENTICATED"
            : tokenStored ? "TOKEN_STORED_HANDSHAKE_PENDING" : "PENDING_SERVER_AUTHORIZATION_AND_SCHEMA_VALIDATION";
        String message = connected
            ? "Credencial MFIT armazenada no cofre local e conexão MCP marcada como conectada. As ferramentas continuam sujeitas à autorização por operação."
            : "Conexão MFIT cadastrada, mas ainda sem sessão servidor-a-servidor comprovadamente autenticada. Nenhuma escrita externa será presumida.";
        return new MfitConnectionStatusView(
            status,
            connection.transportType().name(),
            "mcp.mfitpersonal.com.br",
            adapterStatus,
            message
        );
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
        if (capability.readOnly()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Read-only MFIT capabilities cannot create mutation previews.");
        }
        if (!StringUtils.hasText(operationSummary) || operationSummary.trim().length() > 400) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Operation summary must contain between 1 and 400 characters.");
        }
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
            Map<String, Object> safePayload = new java.util.LinkedHashMap<>(
                previewPayload == null ? Map.of() : previewPayload
            );
            // Client input can never claim that the external provider actually previewed a mutation.
            safePayload.put("providerPreviewExecuted", false);
            safePayload.put("previewOrigin", "KOVIAN_LOCAL");
            payloadJson = objectMapper.writeValueAsString(safePayload);
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid preview payload JSON.");
        }

        if (payloadJson.length() > 65536) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "MFIT preview payload exceeds the 64 KB safety limit.");
        }

        UUID id = UUID.randomUUID();
        Instant now = Instant.now();
        int inserted = jdbcTemplate.update("""
            INSERT INTO trainer_mfit_sync_operations (
                id, tenant_id, customer_id, capability_key, operation_summary,
                preview_payload, idempotency_key, status, requires_reconciliation,
                created_by_membership_id, created_at, updated_at
            ) VALUES (?, ?, ?, ?, ?, CAST(? AS jsonb), ?, 'PREVIEWED', ?, ?, ?, ?)
            ON CONFLICT (tenant_id, idempotency_key) DO NOTHING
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

        if (inserted == 0) {
            return findByIdempotencyKey(tenantId, normalizedKey).orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Idempotent MFIT operation already exists but could not be reloaded."));
        }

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

        if (!"PREVIEWED".equals(current.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only a PREVIEWED MFIT operation can be approved.");
        }

        Instant now = Instant.now();
        int updated = jdbcTemplate.update("""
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
        if (updated != 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "MFIT operation changed while approval was being recorded. Reload and review it again.");
        }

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

        Optional<MfitSyncOperationView> operation = findOperationById(tenantId, operationId);
        if (operation.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "MFIT operation not found in this workspace.");
        }
        if (updated == 0 && !"CANCELLED".equals(operation.get().status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only pending MFIT operations can be cancelled.");
        }
        return operation.get();
    }

    private Optional<MfitSyncOperationView> findOperationById(UUID tenantId, UUID operationId) {
        List<MfitSyncOperationView> matches = jdbcTemplate.query("""
            SELECT id, customer_id, capability_key, operation_summary, status,
                   idempotency_key, requires_reconciliation, approved_at, created_at
              FROM trainer_mfit_sync_operations
             WHERE tenant_id = ? AND id = ?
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
                "Governed MFIT operation ledger entry"
            ),
            tenantId,
            operationId
        );
        return matches.stream().findFirst();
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
        List<MfitSyncOperationView> ops = jdbcTemplate.query("""
            SELECT id, customer_id, capability_key, operation_summary, status,
                   idempotency_key, requires_reconciliation, approved_at, created_at
              FROM trainer_mfit_sync_operations
             WHERE tenant_id = ? AND id = ?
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
                ""
            ),
            tenantId,
            operationId
        );
        if (ops.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "MFIT operation not found in this workspace.");
        }
        MfitSyncOperationView current = ops.get(0);
        if (!List.of("PREVIEWED", "APPROVED_PENDING_TRANSPORT").contains(current.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only pending MFIT operations can be reconciled.");
        }
        if (resolutionNote != null && resolutionNote.length() > 500) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Reconciliation note cannot exceed 500 characters.");
        }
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
            default -> throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Unsupported reconciliation action: " + action + ". Allowed: MARK_CONFLICT, REJECT"
            );
        }

        int updated = jdbcTemplate.update("""
            UPDATE trainer_mfit_sync_operations
               SET status = ?,
                   preview_payload = jsonb_set(
                       COALESCE(preview_payload, '{}'::jsonb),
                       '{reconciliationNote}',
                       to_jsonb(?::text),
                       true
                   ),
                   updated_at = now()
             WHERE tenant_id = ? AND id = ?
               AND status IN ('PREVIEWED', 'APPROVED_PENDING_TRANSPORT')
            """,
            nextDbStatus,
            nextErrorDetails,
            tenantId,
            operationId
        );
        if (updated != 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "MFIT operation changed while reconciliation was being recorded. Reload the operation.");
        }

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
                   idempotency_key, preview_payload ->> 'reconciliationNote' AS reconciliation_note, updated_at
              FROM trainer_mfit_sync_operations
             WHERE tenant_id = ?
             ORDER BY updated_at DESC
             LIMIT 100
            """,
            (rs, idx) -> {
                String capKey = rs.getString("capability_key");
                String st = rs.getString("status");
                String err = rs.getString("reconciliation_note");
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

    public record MfitConnectionStatusView(
        String connectionStatus,
        String transport,
        String endpointHost,
        String adapterStatus,
        String message
    ) {}
    public record MfitReconciliationEntryView(
        UUID id,
        UUID customerId,
        String capabilityKey,
        String operationSummary,
        String dataOrigin,
        String reconciliationState,
        String ledgerStatus,
        @JsonIgnore String idempotencyKey,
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
        @JsonIgnore String idempotencyKey,
        boolean requiresReconciliation,
        String approvedAt,
        String createdAt,
        String message
    ) {}
}
