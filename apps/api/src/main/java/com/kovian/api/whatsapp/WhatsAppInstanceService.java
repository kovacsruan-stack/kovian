package com.kovian.api.whatsapp;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages WhatsApp instances for KOVIAN tenants.
 * Coordinates database state with Evolution API.
 */
@Service
public class WhatsAppInstanceService {
    private static final Logger log = LoggerFactory.getLogger(WhatsAppInstanceService.class);

    private final JdbcTemplate jdbcTemplate;
    private final EvolutionApiClient apiClient;

    public WhatsAppInstanceService(JdbcTemplate jdbcTemplate, EvolutionApiClient apiClient) {
        this.jdbcTemplate = jdbcTemplate;
        this.apiClient = apiClient;
    }

    public record InstanceView(
            UUID id,
            UUID tenantId,
            String instanceName,
            String connectionStatus,
            String qrCode,
            String phoneNumber,
            String profileName,
            Instant lastConnectedAt,
            Instant lastDisconnectedAt,
            boolean isConfigured
    ) {}

    @Transactional
    public InstanceView getOrCreateTenantInstance(UUID tenantId, String requestedName) {
        String instanceName = (requestedName != null && !requestedName.isBlank())
                ? requestedName.trim()
                : (apiClient.isConfigured() ? apiClient.getDefaultInstance() : "studio-rk");

        List<InstanceView> existing = jdbcTemplate.query("""
            SELECT id, tenant_id, instance_name, connection_status, qr_code,
                   phone_number, profile_name, last_connected_at, last_disconnected_at
              FROM public.whatsapp_instances
             WHERE tenant_id = ? AND instance_name = ?
            """,
            (rs, rowNum) -> new InstanceView(
                rs.getObject("id", UUID.class),
                rs.getObject("tenant_id", UUID.class),
                rs.getString("instance_name"),
                rs.getString("connection_status"),
                rs.getString("qr_code"),
                rs.getString("phone_number"),
                rs.getString("profile_name"),
                rs.getTimestamp("last_connected_at") != null ? rs.getTimestamp("last_connected_at").toInstant() : null,
                rs.getTimestamp("last_disconnected_at") != null ? rs.getTimestamp("last_disconnected_at").toInstant() : null,
                apiClient.isConfigured()
            ),
            tenantId, instanceName
        );

        if (!existing.isEmpty()) {
            return existing.get(0);
        }

        UUID id = UUID.randomUUID();
        jdbcTemplate.update("""
            INSERT INTO public.whatsapp_instances (id, tenant_id, instance_name, connection_status, created_at, updated_at)
            VALUES (?, ?, ?, 'DISCONNECTED', now(), now())
            ON CONFLICT (tenant_id, instance_name) DO UPDATE SET updated_at = now()
            """,
            id, tenantId, instanceName
        );

        return new InstanceView(id, tenantId, instanceName, "DISCONNECTED", null, null, null, null, null, apiClient.isConfigured());
    }

    @Transactional
    public InstanceView getStatus(UUID tenantId, String requestedName) {
        InstanceView current = getOrCreateTenantInstance(tenantId, requestedName);
        if (!apiClient.isConfigured()) {
            return current;
        }

        try {
            EvolutionApiClient.ConnectionStateResult stateResult = apiClient.getConnectionState(current.instanceName());
            String newStatus = stateResult.connected() ? "CONNECTED" : ("connecting".equalsIgnoreCase(stateResult.state()) ? "CONNECTING" : "DISCONNECTED");

            if (!newStatus.equalsIgnoreCase(current.connectionStatus())) {
                jdbcTemplate.update("""
                    UPDATE public.whatsapp_instances
                       SET connection_status = ?,
                           updated_at = now(),
                           last_connected_at = CASE WHEN ? = 'CONNECTED' THEN now() ELSE last_connected_at END,
                           last_disconnected_at = CASE WHEN ? = 'DISCONNECTED' THEN now() ELSE last_disconnected_at END
                     WHERE id = ?
                    """,
                    newStatus, newStatus, newStatus, current.id()
                );
                return new InstanceView(
                    current.id(), current.tenantId(), current.instanceName(), newStatus,
                    current.qrCode(), current.phoneNumber(), current.profileName(),
                    "CONNECTED".equals(newStatus) ? Instant.now() : current.lastConnectedAt(),
                    "DISCONNECTED".equals(newStatus) ? Instant.now() : current.lastDisconnectedAt(),
                    true
                );
            }
        } catch (Exception ex) {
            log.warn("Failed to refresh connection state from Evolution API: {}", ex.getMessage());
        }

        return current;
    }

    @Transactional
    public InstanceView connect(UUID tenantId, String requestedName) {
        InstanceView current = getOrCreateTenantInstance(tenantId, requestedName);
        if (!apiClient.isConfigured()) {
            throw new IllegalStateException("Evolution API is not configured or disabled.");
        }

        try {
            // First ensure instance is created in Evolution API
            try {
                apiClient.createInstance(current.instanceName(), null);
            } catch (Exception e) {
                // If instance already exists, createInstance throws 403/400 which is normal
                log.debug("Instance creation attempt: {}", e.getMessage());
            }

            EvolutionApiClient.InstanceConnectResult connectResult = apiClient.connectInstance(current.instanceName());
            String newStatus = "open".equalsIgnoreCase(connectResult.state()) ? "CONNECTED" : "CONNECTING";
            String qrCode = connectResult.base64Qr();

            jdbcTemplate.update("""
                UPDATE public.whatsapp_instances
                   SET connection_status = ?,
                       qr_code = ?,
                       updated_at = now(),
                       last_connected_at = CASE WHEN ? = 'CONNECTED' THEN now() ELSE last_connected_at END
                 WHERE id = ?
                """,
                newStatus, qrCode, newStatus, current.id()
            );

            return new InstanceView(
                current.id(), current.tenantId(), current.instanceName(), newStatus,
                qrCode, current.phoneNumber(), current.profileName(),
                "CONNECTED".equals(newStatus) ? Instant.now() : current.lastConnectedAt(),
                current.lastDisconnectedAt(), true
            );
        } catch (Exception ex) {
            log.error("Failed to connect WhatsApp instance {}: {}", current.instanceName(), ex.getMessage());
            throw new RuntimeException("Falha ao conectar instância no WhatsApp Evolution API: " + ex.getMessage(), ex);
        }
    }

    @Transactional
    public InstanceView disconnect(UUID tenantId, String requestedName) {
        InstanceView current = getOrCreateTenantInstance(tenantId, requestedName);
        if (apiClient.isConfigured()) {
            try {
                apiClient.logoutInstance(current.instanceName());
            } catch (Exception ex) {
                log.warn("Failed to logout instance from provider: {}", ex.getMessage());
            }
        }

        jdbcTemplate.update("""
            UPDATE public.whatsapp_instances
               SET connection_status = 'DISCONNECTED',
                   qr_code = NULL,
                   last_disconnected_at = now(),
                   updated_at = now()
             WHERE id = ?
            """,
            current.id()
        );

        return new InstanceView(
            current.id(), current.tenantId(), current.instanceName(), "DISCONNECTED",
            null, current.phoneNumber(), current.profileName(), current.lastConnectedAt(),
            Instant.now(), apiClient.isConfigured()
        );
    }

    @Transactional
    public void updateInstanceStatusFromWebhook(String instanceName, String status, String phoneNumber, String profileName) {
        jdbcTemplate.update("""
            UPDATE public.whatsapp_instances
               SET connection_status = ?,
                   phone_number = COALESCE(?, phone_number),
                   profile_name = COALESCE(?, profile_name),
                   last_connected_at = CASE WHEN ? = 'CONNECTED' THEN now() ELSE last_connected_at END,
                   last_disconnected_at = CASE WHEN ? = 'DISCONNECTED' THEN now() ELSE last_disconnected_at END,
                   qr_code = CASE WHEN ? = 'CONNECTED' THEN NULL ELSE qr_code END,
                   updated_at = now()
             WHERE instance_name = ?
            """,
            status, phoneNumber, profileName, status, status, status, instanceName
        );
    }
}
