package com.dev.quikkkk.modules.ai.service;

import tools.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Service
public class AIAActionFailureService {
    private final NamedParameterJdbcTemplate jdbc;
    private final ObjectMapper mapper;

    public AIAActionFailureService(NamedParameterJdbcTemplate jdbc, ObjectMapper mapper) {
        this.jdbc = jdbc;
        this.mapper = mapper;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordExecutionFailure(
        String actionId,
        String clientId,
        String actionType,
        String entityId,
        String errorMessage
    ) {
        String safeMessage = normalize(errorMessage);

        jdbc.update("""
            UPDATE ai_action_registry
            SET status='FAILED',
                error_message=:error,
                failed_date=:date
            WHERE id=:id
              AND client_id=:client
              AND status='EXECUTING'
            """,
            new MapSqlParameterSource()
                .addValue("id", actionId)
                .addValue("client", clientId)
                .addValue("error", safeMessage)
                .addValue("date", LocalDateTime.now())
        );

        jdbc.update("""
            INSERT INTO ai_action_audit_snapshots(
                id, action_id, client_id, phase, entity_type, entity_id,
                before_state, after_state, changed_fields, created_by
            )
            VALUES(
                :id, :action, :client, 'FAILURE', :type, :entity,
                NULL, NULL, :changed, :user
            )
            """,
            new MapSqlParameterSource()
                .addValue("id", UUID.randomUUID().toString())
                .addValue("action", actionId)
                .addValue("client", clientId)
                .addValue("type", actionType)
                .addValue("entity", entityId == null ? "unknown" : entityId)
                .addValue("changed", writeJson(Map.of(
                    "error", safeMessage,
                    "rolledBackTransaction", true
                )))
                .addValue("user", "SYSTEM")
        );
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public int recoverStaleExecutingActions(long timeoutMinutes) {
        LocalDateTime threshold = LocalDateTime.now().minusMinutes(timeoutMinutes);
        String error = "Execução recuperada automaticamente após exceder o tempo máximo permitido.";

        var stale = jdbc.queryForList("""
            SELECT id, client_id, action_type
            FROM ai_action_registry
            WHERE status='EXECUTING'
              AND executing_date IS NOT NULL
              AND executing_date < :threshold
            ORDER BY executing_date ASC
            LIMIT 100
            FOR UPDATE SKIP LOCKED
            """,
            Map.of("threshold", threshold)
        );

        int recovered = 0;
        for (var row : stale) {
            int updated = jdbc.update("""
                UPDATE ai_action_registry
                SET status='FAILED',
                    error_message=:error,
                    failed_date=CURRENT_TIMESTAMP
                WHERE id=:id AND status='EXECUTING'
                """,
                new MapSqlParameterSource()
                    .addValue("id", row.get("id"))
                    .addValue("error", error)
            );

            if (updated == 1) {
                recovered++;
                jdbc.update("""
                    INSERT INTO ai_action_audit_snapshots(
                        id, action_id, client_id, phase, entity_type, entity_id,
                        before_state, after_state, changed_fields, created_by
                    )
                    VALUES(
                        :id, :action, :client, 'RECOVERY', :type, :entity,
                        NULL, NULL, :changed, 'SYSTEM'
                    )
                    """,
                    new MapSqlParameterSource()
                        .addValue("id", UUID.randomUUID().toString())
                        .addValue("action", row.get("id"))
                        .addValue("client", row.get("client_id"))
                        .addValue("type", row.get("action_type"))
                        .addValue("entity", "unknown")
                        .addValue("changed", writeJson(Map.of(
                            "reason", error,
                            "timeoutMinutes", timeoutMinutes
                        ))));
            }
        }

        return recovered;
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return "Falha não especificada durante a execução da ação.";
        }
        return value.length() > 2000 ? value.substring(0, 2000) : value;
    }

    private String writeJson(Object value) {
        try {
            return mapper.writeValueAsString(value);
        } catch (Exception ignored) {
            return "{}";
        }
    }
}
