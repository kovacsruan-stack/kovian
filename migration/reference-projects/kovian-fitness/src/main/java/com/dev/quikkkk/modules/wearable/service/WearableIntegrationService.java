package com.dev.quikkkk.modules.wearable.service;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.user.service.TrainerClientAccessPolicy;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class WearableIntegrationService {
    private static final String CONSENT_VERSION = "2026-09-v1";
    private final NamedParameterJdbcTemplate jdbc;
    private final TrainerClientAccessPolicy accessPolicy;
    private final ObjectMapper objectMapper;

    private static final Map<String, List<String>> PROVIDER_SCOPES = Map.of(
            "APPLE_HEALTH", List.of("steps","sleep","heart_rate","calories","distance","activity"),
            "HEALTH_CONNECT", List.of("steps","sleep","heart_rate","calories","distance","activity"),
            "GARMIN", List.of("steps","sleep","heart_rate","calories","distance","activity","recovery"),
            "FITBIT", List.of("steps","sleep","heart_rate","calories","distance","activity"),
            "POLAR", List.of("heart_rate","sleep","activity","distance","calories","recovery"),
            "STRAVA", List.of("activity","distance","calories","heart_rate")
    );

    @Transactional(readOnly = true)
    public List<Map<String,Object>> connections(UserPrincipal principal, String clientId) {
        authorize(principal, clientId);
        return jdbc.queryForList("""
            SELECT id,provider,status,scopes,external_account_id externalAccountId,
                   token_expires_at tokenExpiresAt,consent_version consentVersion,
                   consent_granted_at consentGrantedAt,revoked_at revokedAt,
                   last_sync_at lastSyncAt,next_sync_at nextSyncAt,
                   failure_count failureCount,last_error lastError
            FROM wearable_connections WHERE client_id=:client ORDER BY provider
            """, Map.of("client", clientId));
    }

    @Transactional
    public Map<String,Object> connect(UserPrincipal principal, String clientId, String provider, boolean consentGranted) {
        authorize(principal, clientId);
        String normalized = normalizeProvider(provider);
        if (!consentGranted) throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);
        List<String> scopes = PROVIDER_SCOPES.get(normalized);
        if (scopes == null) throw new IllegalArgumentException("Unsupported wearable provider: " + provider);
        String id;
        try {
            id = jdbc.queryForObject("SELECT id FROM wearable_connections WHERE client_id=:client AND provider=:provider",
                    Map.of("client", clientId, "provider", normalized), String.class);
        } catch (Exception ignored) { id = UUID.randomUUID().toString(); }

        MapSqlParameterSource p = new MapSqlParameterSource()
                .addValue("id", id).addValue("client", clientId).addValue("provider", normalized)
                .addValue("scopes", String.join(" ", scopes)).addValue("version", CONSENT_VERSION);
        if (exists(id)) {
            jdbc.update("""
                UPDATE wearable_connections SET status='CONNECTED',scopes=:scopes,consent_version=:version,
                       consent_granted_at=CURRENT_TIMESTAMP,revoked_at=NULL,last_error=NULL,
                       failure_count=0,last_modified_date=CURRENT_TIMESTAMP WHERE id=:id
                """, p);
        } else {
            jdbc.update("""
                INSERT INTO wearable_connections
                (id,client_id,provider,status,scopes,consent_version,consent_granted_at)
                VALUES(:id,:client,:provider,'CONNECTED',:scopes,:version,CURRENT_TIMESTAMP)
                """, p);
        }
        jdbc.update("""
            INSERT INTO wearable_consents(id,client_id,provider,consent_version,scopes,source)
            VALUES(:id,:client,:provider,:version,:scopes,'TEAM_RK')
            ON CONFLICT (client_id,provider,consent_version) DO NOTHING
            """, new MapSqlParameterSource().addValues(Map.of(
                "id", UUID.randomUUID().toString(),"client",clientId,"provider",normalized,
                "version",CONSENT_VERSION,"scopes",String.join(" ",scopes))));
        audit(clientId, id, normalized, "CONSENT_GRANTED", null, Map.of("scopes", scopes));
        return connections(principal, clientId).stream().filter(x -> normalized.equals(x.get("provider"))).findFirst().orElseThrow();
    }

    @Transactional
    public void disconnect(UserPrincipal principal, String clientId, String provider) {
        authorize(principal, clientId);
        String normalized = normalizeProvider(provider);
        int updated = jdbc.update("""
            UPDATE wearable_connections SET status='REVOKED',revoked_at=CURRENT_TIMESTAMP,
                   access_token_ref=NULL,refresh_token_ref=NULL,last_error=NULL,last_modified_date=CURRENT_TIMESTAMP
            WHERE client_id=:client AND provider=:provider
            """, Map.of("client", clientId, "provider", normalized));
        if (updated > 0) {
            jdbc.update("""
                UPDATE wearable_consents SET revoked_at=CURRENT_TIMESTAMP
                WHERE client_id=:client AND provider=:provider AND revoked_at IS NULL
                """, Map.of("client",clientId,"provider",normalized));
            audit(clientId, null, normalized, "CONSENT_REVOKED", null, Map.of());
        }
    }

    @Transactional
    public Map<String,Object> ingest(UserPrincipal principal, String clientId, Map<String,Object> payload) {
        authorize(principal, clientId);
        String provider = normalizeProvider(String.valueOf(payload.get("provider")));
        if (!PROVIDER_SCOPES.containsKey(provider)) throw new IllegalArgumentException("Unsupported wearable provider");
        String metric = String.valueOf(payload.get("metricType")).trim().toUpperCase();
        String measuredAtRaw = String.valueOf(payload.get("measuredAt"));
        LocalDateTime measuredAt = LocalDateTime.parse(measuredAtRaw);
        Object valueObj = payload.get("value");
        Double value = valueObj == null ? null : ((Number)valueObj).doubleValue();
        String unit = payload.get("unit") == null ? null : String.valueOf(payload.get("unit"));
        String externalId = payload.get("externalRecordId") == null ? null : String.valueOf(payload.get("externalRecordId"));
        String canonical = provider + "|" + metric + "|" + measuredAt + "|" + value + "|" + unit + "|" + externalId;
        String hash = sha256(canonical);
        String id = UUID.randomUUID().toString();
        int inserted = jdbc.update("""
            INSERT INTO wearable_activity_samples
            (id,client_id,provider,metric_type,measured_at,value,unit,external_record_id,payload_hash,metadata)
            VALUES(:id,:client,:provider,:metric,:measured,:value,:unit,:external,:hash,CAST(:metadata AS jsonb))
            ON CONFLICT (client_id,provider,metric_type,measured_at,payload_hash) DO NOTHING
            """, new MapSqlParameterSource()
                .addValue("id", id).addValue("client", clientId).addValue("provider", provider)
                .addValue("metric", metric).addValue("measured", measuredAt).addValue("value", value)
                .addValue("unit", unit).addValue("external", externalId).addValue("hash", hash)
                .addValue("metadata", toJson(payload.get("metadata"))));
        if (inserted == 1) audit(clientId, null, provider, "DATA_INGESTED", null, Map.of("metricType",metric));
        return Map.of("inserted", inserted == 1, "provider", provider, "metricType", metric, "payloadHash", hash);
    }

    @Transactional(readOnly = true)
    public Map<String,Object> summary(UserPrincipal principal, String clientId, int days) {
        authorize(principal, clientId);
        int safeDays = Math.max(1, Math.min(days, 90));
        List<Map<String,Object>> metrics = jdbc.queryForList("""
            SELECT metric_type metricType,unit,COUNT(*) samples,
                   MIN(measured_at) firstMeasuredAt,MAX(measured_at) lastMeasuredAt,
                   AVG(value) averageValue,SUM(value) totalValue
            FROM wearable_activity_samples
            WHERE client_id=:client AND measured_at>=CURRENT_TIMESTAMP-(:days * INTERVAL '1 day')
            GROUP BY metric_type,unit ORDER BY metric_type,unit
            """, Map.of("client",clientId,"days",safeDays));
        return Map.of("days",safeDays,"metrics",metrics);
    }

    @Transactional
    public Map<String,Object> sync(UserPrincipal principal, String clientId, String provider) {
        authorize(principal, clientId);
        String normalized = normalizeProvider(provider);
        Map<String,Object> connection = jdbc.queryForMap("""
            SELECT id,status,last_sync_at lastSyncAt,COALESCE(failure_count,0) failureCount
            FROM wearable_connections WHERE client_id=:client AND provider=:provider
            """, Map.of("client",clientId,"provider",normalized));
        if (!"CONNECTED".equals(connection.get("status"))) {
            throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);
        }
        String runId = UUID.randomUUID().toString();
        jdbc.update("INSERT INTO wearable_sync_runs(id,connection_id,status) VALUES(:id,:connection,'RUNNING')",
                Map.of("id",runId,"connection",connection.get("id")));
        // Real provider pull adapters are intentionally gated by provider credentials/access.
        // Device-local sources (Apple Health/Health Connect) push normalized samples through ingest().
        jdbc.update("""
            UPDATE wearable_connections SET last_sync_at=CURRENT_TIMESTAMP,next_sync_at=CURRENT_TIMESTAMP+INTERVAL '15 minutes',
                   failure_count=0,last_error=NULL,last_modified_date=CURRENT_TIMESTAMP WHERE id=:id
            """, Map.of("id",connection.get("id")));
        jdbc.update("""
            UPDATE wearable_sync_runs SET status='NO_PROVIDER_ADAPTER',finished_at=CURRENT_TIMESTAMP,
                   error_code='ADAPTER_NOT_CONFIGURED',error_message='Provider credentials/API access are not configured in this environment'
            WHERE id=:id
            """, Map.of("id",runId));
        audit(clientId, String.valueOf(connection.get("id")), normalized, "SYNC_REQUESTED", null, Map.of("runId",runId));
        return Map.of("runId",runId,"provider",normalized,"status","NO_PROVIDER_ADAPTER");
    }

    private boolean exists(String id) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM wearable_connections WHERE id=:id", Map.of("id",id), Integer.class) > 0;
    }

    private void audit(String clientId,String connectionId,String provider,String action,String correlationId,Map<String,Object> details) {
        jdbc.update("""
            INSERT INTO wearable_audit_events(id,client_id,connection_id,provider,action,correlation_id,details)
            VALUES(:id,:client,:connection,:provider,:action,:correlation,CAST(:details AS jsonb))
            """, new MapSqlParameterSource()
                .addValue("id",UUID.randomUUID().toString()).addValue("client",clientId)
                .addValue("connection",connectionId).addValue("provider",provider).addValue("action",action)
                .addValue("correlation",correlationId).addValue("details",toJson(details)));
    }

    private String toJson(Object data) {
        try {
            return data == null ? "{}" : objectMapper.writeValueAsString(data);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Invalid wearable JSON payload", e);
        }
    }

    private String sha256(String value) {
        try {
            byte[] bytes=MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb=new StringBuilder();
            for(byte b:bytes) sb.append(String.format("%02x",b));
            return sb.toString();
        } catch(Exception e) { throw new IllegalStateException(e); }
    }

    private String normalizeProvider(String provider) {
        return provider == null ? "" : provider.trim().toUpperCase().replace('-','_').replace(' ','_');
    }

    public String clientIdForPrincipal(UserPrincipal principal) {
        try {
            return jdbc.queryForObject(
                    "SELECT id FROM client_profiles WHERE user_id=:uid AND active=true",
                    Map.of("uid", principal.id()), String.class);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);
        }
    }

    private void authorize(UserPrincipal principal,String clientId) {
        if (principal == null || clientId == null || clientId.isBlank()) throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);
        if (principal.roles().contains("CLIENT")) {
            String own = clientIdForPrincipal(principal);
            if (!clientId.equals(own)) throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);
            return;
        }
        if (!accessPolicy.hasAccess(principal,clientId)) throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);
    }
}
