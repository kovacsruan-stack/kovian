package com.dev.quikkkk.modules.ai.service;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.security.UserPrincipal;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class WorkoutActionHandler implements DomainActionHandler {
    private final NamedParameterJdbcTemplate jdbc;

    public WorkoutActionHandler(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public boolean supports(String actionType) {
        return "APPLY_WORKOUT_EXERCISE_SUBSTITUTION".equals(actionType);
    }

    @Override
    public Map<String, Object> preview(UserPrincipal actor, String clientId, Map<String, Object> payload) {
        String itemId = required(payload, "workoutPlanExerciseId");
        String targetId = required(payload, "targetExerciseId");
        String sourceId = required(payload, "sourceExerciseId");

        Map<String, Object> row = jdbc.queryForMap("""
            SELECT wpe.id,
                   wpe.exercise_id AS source_exercise_id,
                   se.name AS source_name,
                   te.id AS target_exercise_id,
                   te.name AS target_name,
                   wp.name AS plan_name
            FROM workout_plan_exercises wpe
            JOIN exercises se ON se.id = wpe.exercise_id
            JOIN exercises te ON te.id = :target
            JOIN workout_plans wp ON wp.id = wpe.workout_plan_id
            JOIN client_workout_plans cwp ON cwp.workout_plan_id = wp.id
            WHERE wpe.id = :item
              AND cwp.client_id = :client
              AND te.active = true
            """,
            new MapSqlParameterSource()
                .addValue("item", itemId)
                .addValue("target", targetId)
                .addValue("client", clientId)
        );

        if (!sourceId.equals(String.valueOf(row.get("source_exercise_id")))) {
            throw invalid("O exercício de origem não corresponde ao treino atual.");
        }

        Map<String,Object> before=state(clientId,itemId);
        Map<String,Object> after=new LinkedHashMap<>(before);
        after.put("exercise_id",targetId);
        return new LinkedHashMap<>(Map.of(
            "type", "WORKOUT_EXERCISE_SUBSTITUTION",
            "plan", row.get("plan_name"),
            "from", row.get("source_name"),
            "to", row.get("target_name"),
            "before", before,
            "after", after,
            "message", "Substituir o exercício no treino atribuído ao aluno."
        ));
    }

    @Override
    public Map<String, Object> execute(UserPrincipal actor, String clientId, Map<String, Object> payload) {
        String itemId = required(payload, "workoutPlanExerciseId");
        String targetId = required(payload, "targetExerciseId");
        String sourceId = required(payload, "sourceExerciseId");

        int changed = jdbc.update("""
            UPDATE workout_plan_exercises wpe
            SET exercise_id = :target,
                last_modified_date = CURRENT_TIMESTAMP,
                last_modified_by = :user
            WHERE wpe.id = :item
              AND wpe.exercise_id = :source
              AND EXISTS (
                  SELECT 1
                  FROM workout_plans wp
                  JOIN client_workout_plans cwp ON cwp.workout_plan_id = wp.id
                  WHERE wp.id = wpe.workout_plan_id
                    AND cwp.client_id = :client
              )
            """,
            new MapSqlParameterSource()
                .addValue("item", itemId)
                .addValue("target", targetId)
                .addValue("source", sourceId)
                .addValue("client", clientId)
                .addValue("user", actor.id())
        );

        if (changed != 1) {
            throw invalid("Não foi possível aplicar a substituição do exercício.");
        }

        return Map.of(
            "changed", true,
            "entity", "workout_plan_exercise",
            "entityId", itemId
        );
    }

    @Override
    public Map<String, Object> snapshot(UserPrincipal actor, String clientId, Map<String, Object> payload) {
        return state(clientId, required(payload, "workoutPlanExerciseId"));
    }

    @Override
    public Map<String, Object> rollback(
        UserPrincipal actor,
        String clientId,
        Map<String, Object> payload,
        Map<String, Object> beforeState,
        Map<String, Object> afterState
    ) {
        String itemId = required(payload, "workoutPlanExerciseId");
        String sourceExerciseId = requiredState(beforeState, "exercise_id");
        String currentExerciseId = requiredState(afterState, "exercise_id");

        int changed = jdbc.update("""
            UPDATE workout_plan_exercises wpe
            SET exercise_id = :source,
                last_modified_date = CURRENT_TIMESTAMP,
                last_modified_by = :user
            WHERE wpe.id = :item
              AND wpe.exercise_id = :current
              AND EXISTS (
                  SELECT 1
                  FROM workout_plans wp
                  JOIN client_workout_plans cwp ON cwp.workout_plan_id = wp.id
                  WHERE wp.id = wpe.workout_plan_id
                    AND cwp.client_id = :client
              )
            """,
            new MapSqlParameterSource()
                .addValue("item", itemId)
                .addValue("source", sourceExerciseId)
                .addValue("current", currentExerciseId)
                .addValue("client", clientId)
                .addValue("user", actor.id())
        );

        if (changed != 1) {
            throw invalid("O estado atual mudou; rollback não aplicado.");
        }

        return state(clientId, itemId);
    }

    private Map<String, Object> state(String clientId, String itemId) {
        return jdbc.queryForMap("""
            SELECT wpe.id,
                   wpe.exercise_id,
                   wpe.day_number,
                   wpe.position,
                   wpe.sets,
                   wpe.min_reps,
                   wpe.max_reps,
                   wpe.target_load,
                   wpe.target_rpe,
                   wpe.target_rir,
                   wpe.rest_seconds,
                   wpe.duration_seconds
            FROM workout_plan_exercises wpe
            JOIN workout_plans wp ON wp.id = wpe.workout_plan_id
            JOIN client_workout_plans cwp ON cwp.workout_plan_id = wp.id
            WHERE wpe.id = :item
              AND cwp.client_id = :client
            """,
            new MapSqlParameterSource()
                .addValue("item", itemId)
                .addValue("client", clientId)
        );
    }

    private String required(Map<String, Object> payload, String key) {
        Object value = payload.get(key);
        if (value == null || value.toString().isBlank()) {
            throw invalid("Payload inválido: " + key);
        }
        return value.toString();
    }

    private String requiredState(Map<String, Object> state, String key) {
        Object value = state.get(key);
        if (value == null || value.toString().isBlank()) {
            throw invalid("Snapshot inválido: " + key);
        }
        return value.toString();
    }

    private BusinessException invalid(String message) {
        return new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.INVALID_REQUEST);
    }
}
