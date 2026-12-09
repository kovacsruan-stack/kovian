package com.dev.quikkkk.modules.ai.service;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.security.UserPrincipal;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Service
public class AIAActionExecutionService {
    private final NamedParameterJdbcTemplate jdbc;
    private final ObjectMapper mapper;
    private final java.util.List<DomainActionHandler> handlers;

    public AIAActionExecutionService(
        NamedParameterJdbcTemplate jdbc,
        ObjectMapper mapper,
        java.util.List<DomainActionHandler> handlers
    ) {
        this.jdbc = jdbc;
        this.mapper = mapper;
        this.handlers = handlers;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Map<String,Object> executeClaimed(
        UserPrincipal actor,
        String clientId,
        String actionId
    ) {
        Map<String,Object> action = jdbc.queryForMap("""
            SELECT *
            FROM ai_action_registry
            WHERE id=:id
              AND client_id=:client
              AND status='EXECUTING'
            """,
            Map.of("id", actionId, "client", clientId)
        );

        String actionType = String.valueOf(action.get("action_type"));
        DomainActionHandler handler = handler(actionType);

        Map<String,Object> review = jdbc.queryForMap(
            "SELECT status FROM ai_recommendation_reviews WHERE id=:id",
            Map.of("id", action.get("recommendation_review_id"))
        );
        if (!"APPROVED".equals(String.valueOf(review.get("status")))) {
            throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.FORBIDDEN_ACCESS);
        }

        if (!"OPEN_FOR_MANUAL_APPLICATION".equals(actionType)
            && !"MARK_RECOMMENDATION_APPLIED".equals(actionType)
            && handler == null) {
            throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.INVALID_REQUEST);
        }

        try {
            Map<String,Object> payload = mapper.readValue(
                String.valueOf(action.get("action_payload")),
                new TypeReference<Map<String,Object>>() {}
            );

            String entityId = String.valueOf(
                payload.getOrDefault(
                    "workoutPlanExerciseId",
                    payload.getOrDefault("mealFoodId", "unknown")
                )
            );

            Map<String,Object> before = Map.of();
            if (handler != null) {
                before = handler.snapshot(actor, clientId, payload);
                handler.execute(actor, clientId, payload);
            }

            Map<String,Object> after = Map.of();
            if (handler != null) {
                after = handler.snapshot(actor, clientId, payload);
            }

            jdbc.update("""
                INSERT INTO ai_action_audit_snapshots(
                    id,action_id,client_id,phase,entity_type,entity_id,
                    before_state,after_state,changed_fields,created_by
                ) VALUES(
                    :id,:action,:client,:phase,:entityType,:entityId,
                    :before,:after,:changed,:user
                )
                """,
                new MapSqlParameterSource()
                    .addValue("id", UUID.randomUUID().toString())
                    .addValue("action", actionId)
                    .addValue("client", clientId)
                    .addValue("phase", "EXECUTION")
                    .addValue("entityType", actionType)
                    .addValue("entityId", entityId)
                    .addValue("before", mapper.writeValueAsString(before))
                    .addValue("after", mapper.writeValueAsString(after))
                    .addValue("changed", mapper.writeValueAsString(Map.of()))
                    .addValue("user", actor.id())
            );

            int completed = jdbc.update("""
                UPDATE ai_action_registry
                SET status='EXECUTED',
                    executed_by=:user,
                    executed_date=:date,
                    error_message=NULL
                WHERE id=:id
                  AND client_id=:client
                  AND status='EXECUTING'
                """,
                new MapSqlParameterSource()
                    .addValue("user", actor.id())
                    .addValue("date", LocalDateTime.now())
                    .addValue("id", actionId)
                    .addValue("client", clientId)
            );

            if (completed != 1) {
                throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.INVALID_REQUEST);
            }

            if ("MARK_RECOMMENDATION_APPLIED".equals(actionType)) {
                jdbc.update("""
                    UPDATE ai_recommendation_reviews
                    SET status='APPLIED',
                        reviewed_date=COALESCE(reviewed_date,:date)
                    WHERE id=:review
                      AND status='APPROVED'
                    """,
                    new MapSqlParameterSource()
                        .addValue("review", action.get("recommendation_review_id"))
                        .addValue("date", LocalDateTime.now())
                );
            }

            return Map.of(
                "actionId", actionId,
                "status", "EXECUTED"
            );
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.INVALID_REQUEST);
        }
    }

    private DomainActionHandler handler(String actionType) {
        return handlers.stream()
            .filter(handler -> handler.supports(actionType))
            .findFirst()
            .orElse(null);
    }
}
