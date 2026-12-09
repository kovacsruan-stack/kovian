package com.kovian.api.updater;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kovian.api.updater.UpdateCenterModels.*;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service managing update policies, installation attempts, and structured observability events.
 */
@Service
public class UpdateInstallationService {
    private static final Logger log = LoggerFactory.getLogger(UpdateInstallationService.class);

    private final JdbcTemplate jdbc;
    private final ObjectMapper objectMapper;

    @Autowired
    public UpdateInstallationService(JdbcTemplate jdbc, ObjectMapper objectMapper) {
        this.jdbc = jdbc;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public UpdatePolicyDto getEffectivePolicy(UUID tenantId) {
        setTenantContext(tenantId);
        List<UpdatePolicyDto> policies = jdbc.query("""
            SELECT id, tenant_id, channel, auto_download, require_admin_approval,
                   check_interval_seconds, auto_recovery_enabled, max_postpone_days
              FROM software_update_policies
             WHERE tenant_id IS NOT DISTINCT FROM ?
            """,
            (rs, i) -> mapPolicy(rs),
            tenantId
        );

        if (!policies.isEmpty()) {
            return policies.get(0);
        }

        // Default platform policy conforming to Prompt 34 (Studio RK: BETA channel, auto download, admin approval)
        return new UpdatePolicyDto(
            null,
            tenantId,
            "BETA",
            true,
            true,
            21600,
            true,
            14
        );
    }

    @Transactional
    public UpdatePolicyDto savePolicy(UUID tenantId, String channel, Boolean autoDownload, Boolean requireApproval) {
        setTenantContext(tenantId);
        String chan = channel != null ? channel.toUpperCase() : "BETA";
        boolean autoDl = autoDownload != null ? autoDownload : true;
        boolean reqApp = requireApproval != null ? requireApproval : true;

        jdbc.update("""
            INSERT INTO software_update_policies (
                id, tenant_id, channel, auto_download, require_admin_approval, check_interval_seconds,
                auto_recovery_enabled, max_postpone_days, created_at, updated_at
            ) VALUES (gen_random_uuid(), ?, ?, ?, ?, 21600, true, 14, now(), now())
            ON CONFLICT (tenant_id) DO UPDATE SET
                channel = EXCLUDED.channel,
                auto_download = EXCLUDED.auto_download,
                require_admin_approval = EXCLUDED.require_admin_approval,
                updated_at = now()
            """,
            tenantId, chan, autoDl, reqApp
        );

        return getEffectivePolicy(tenantId);
    }

    @Transactional
    public UUID registerInstallationAttempt(CreateInstallationRequest req) {
        setTenantContext(req.tenantId());
        UUID installationId = UUID.randomUUID();
        String metaStr = "{}";
        try {
            if (req.metadata() != null) metaStr = objectMapper.writeValueAsString(req.metadata());
        } catch (JsonProcessingException e) {
            log.warn("Error serializing metadata: {}", e.getMessage());
        }

        jdbc.update("""
            INSERT INTO software_update_installations (
                id, tenant_id, client_id, previous_version, target_version, channel,
                lifecycle_state, scheduled_at, metadata, created_at, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, now(), ?::jsonb, now(), now())
            """,
            installationId,
            req.tenantId(),
            req.clientId(),
            req.previousVersion(),
            req.targetVersion(),
            req.channel() != null ? req.channel() : "BETA",
            req.lifecycleState() != null ? req.lifecycleState() : "IDLE",
            metaStr
        );

        recordEvent(installationId, req.tenantId(), "UPDATE_CHECK_STARTED", null, Map.of(
            "clientId", req.clientId(),
            "previousVersion", req.previousVersion(),
            "targetVersion", req.targetVersion()
        ));

        log.info("Registered update installation {} for client {} ({} -> {})", installationId, req.clientId(), req.previousVersion(), req.targetVersion());
        return installationId;
    }

    @Transactional
    public void updateInstallationLifecycle(
        UUID tenantId,
        UUID installationId,
        String newState,
        String approvedBy,
        String errorMessage,
        String rollbackReason
    ) {
        setTenantContext(tenantId);
        StringBuilder sql = new StringBuilder("UPDATE software_update_installations SET lifecycle_state = ?, updated_at = now()");
        List<Object> params = new ArrayList<>();
        params.add(newState);

        if ("DOWNLOAD_COMPLETED".equals(newState)) {
            sql.append(", downloaded_at = now()");
        } else if ("INSTALL_APPROVED".equals(newState)) {
            sql.append(", approved_at = now(), approved_by = ?");
            params.add(approvedBy != null ? approvedBy : "admin");
        } else if ("INSTALLING".equals(newState)) {
            sql.append(", install_started_at = now()");
        } else if ("INSTALLED_SUCCESSFULLY".equals(newState)) {
            sql.append(", completed_at = now()");
        } else if ("FAILED".equals(newState) || "RECOVERED".equals(newState)) {
            if (errorMessage != null) {
                sql.append(", error_message = ?");
                params.add(errorMessage);
            }
            if (rollbackReason != null) {
                sql.append(", rollback_reason = ?");
                params.add(rollbackReason);
            }
        }

        sql.append(" WHERE id = ? AND tenant_id = ?");
        params.add(installationId);
        params.add(tenantId);

        int updated = jdbc.update(sql.toString(), params.toArray());
        if (updated != 1) {
            throw new IllegalArgumentException("Update installation was not found for the requested tenant.");
        }
    }

    @Transactional
    public void recordEvent(
        UUID installationId,
        UUID tenantId,
        String eventType,
        String correlationId,
        Map<String, Object> payload
    ) {
        setTenantContext(tenantId);
        Boolean installationBelongsToTenant = jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM software_update_installations WHERE id = ? AND tenant_id = ?)", Boolean.class, installationId, tenantId);
        if (!Boolean.TRUE.equals(installationBelongsToTenant)) {
            throw new IllegalArgumentException("Update installation was not found for the requested tenant.");
        }
        String payloadJson = "{}";
        try {
            if (payload != null) payloadJson = objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            log.warn("Error serializing event payload: {}", e.getMessage());
        }

        jdbc.update("""
            INSERT INTO software_update_events (
                id, installation_id, tenant_id, event_type, correlation_id, payload, created_at
            ) VALUES (gen_random_uuid(), ?, ?, ?, ?, ?::jsonb, now())
            """,
            installationId, tenantId, eventType, correlationId, payloadJson
        );

        log.info("[UPDATE-EVENT] {}: installation={} corr={}", eventType, installationId, correlationId);
    }

    @Transactional(readOnly = true)
    public List<UpdateInstallationRecord> listHistory(UUID tenantId, int limit, int offset) {
        setTenantContext(tenantId);
        int boundedLimit = Math.min(Math.max(limit, 1), 100);
        int boundedOffset = Math.max(offset, 0);

        return jdbc.query("""
            SELECT id, tenant_id, client_id, previous_version, target_version, channel,
                   lifecycle_state, scheduled_at, downloaded_at, approved_at, approved_by,
                   install_started_at, completed_at, error_message, rollback_reason, metadata
              FROM software_update_installations
             WHERE tenant_id IS NOT DISTINCT FROM ?
             ORDER BY created_at DESC
             LIMIT ? OFFSET ?
            """,
            (rs, i) -> mapInstallation(rs),
            tenantId, boundedLimit, boundedOffset
        );
    }

    private void setTenantContext(UUID tenantId) {
        if (tenantId == null) {
            throw new IllegalArgumentException("A tenant ID is required for Update Center operations.");
        }
        String configuredTenant = jdbc.queryForObject(
            "select set_config('kovian.tenant_id', ?, true)",
            String.class,
            tenantId.toString()
        );
        if (!tenantId.toString().equals(configuredTenant)) {
            throw new IllegalStateException("Failed to establish the requested tenant context for Update Center.");
        }
    }
    private UpdatePolicyDto mapPolicy(ResultSet rs) throws SQLException {
        return new UpdatePolicyDto(
            (UUID) rs.getObject("id"),
            (UUID) rs.getObject("tenant_id"),
            rs.getString("channel"),
            rs.getBoolean("auto_download"),
            rs.getBoolean("require_admin_approval"),
            rs.getInt("check_interval_seconds"),
            rs.getBoolean("auto_recovery_enabled"),
            rs.getInt("max_postpone_days")
        );
    }

    private UpdateInstallationRecord mapInstallation(ResultSet rs) throws SQLException {
        Map<String, Object> metadata = Map.of();
        String metaStr = rs.getString("metadata");
        if (metaStr != null && !metaStr.isBlank()) {
            try {
                metadata = objectMapper.readValue(metaStr, Map.class);
            } catch (Exception ignored) {}
        }

        return new UpdateInstallationRecord(
            (UUID) rs.getObject("id"),
            (UUID) rs.getObject("tenant_id"),
            rs.getString("client_id"),
            rs.getString("previous_version"),
            rs.getString("target_version"),
            rs.getString("channel"),
            rs.getString("lifecycle_state"),
            toInstant(rs.getTimestamp("scheduled_at")),
            toInstant(rs.getTimestamp("downloaded_at")),
            toInstant(rs.getTimestamp("approved_at")),
            rs.getString("approved_by"),
            toInstant(rs.getTimestamp("install_started_at")),
            toInstant(rs.getTimestamp("completed_at")),
            rs.getString("error_message"),
            rs.getString("rollback_reason"),
            metadata
        );
    }

    private Instant toInstant(Timestamp ts) {
        return ts != null ? ts.toInstant() : null;
    }
}
