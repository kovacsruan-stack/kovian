package com.dev.quikkkk.modules.ai.service;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.security.UserPrincipal;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class NutritionActionHandler implements DomainActionHandler {
    private final NamedParameterJdbcTemplate jdbc;

    public NutritionActionHandler(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public boolean supports(String actionType) {
        return "APPLY_NUTRITION_FOOD_SUBSTITUTION".equals(actionType);
    }

    @Override
    public Map<String, Object> preview(UserPrincipal actor, String clientId, Map<String, Object> payload) {
        String itemId = required(payload, "mealFoodId");
        String targetId = required(payload, "targetFoodId");
        String sourceId = required(payload, "sourceFoodId");

        Map<String, Object> row = jdbc.queryForMap("""
            SELECT mf.id,
                   mf.food_id AS source_food_id,
                   sf.name AS source_name,
                   tf.id AS target_food_id,
                   tf.name AS target_name,
                   mf.servings,
                   mp.plan_date
            FROM meal_foods mf
            JOIN meals m ON m.id = mf.meal_id
            JOIN meal_plans mp ON mp.id = m.meal_plan_id
            JOIN foods sf ON sf.id = mf.food_id
            JOIN foods tf ON tf.id = :target
            WHERE mf.id = :item
              AND mp.client_id = :client
              AND tf.active = true
            """,
            new MapSqlParameterSource()
                .addValue("item", itemId)
                .addValue("target", targetId)
                .addValue("client", clientId)
        );

        if (!sourceId.equals(String.valueOf(row.get("source_food_id")))) {
            throw invalid("O alimento de origem não corresponde ao plano atual.");
        }

        Map<String,Object> before=state(clientId,itemId);
        Map<String,Object> after=new LinkedHashMap<>(before);
        after.put("food_id",targetId);
        return new LinkedHashMap<>(Map.of(
            "type", "NUTRITION_FOOD_SUBSTITUTION",
            "date", row.get("plan_date"),
            "from", row.get("source_name"),
            "to", row.get("target_name"),
            "servings", row.get("servings"),
            "before", before,
            "after", after,
            "message", "Substituir o alimento mantendo a porção cadastrada."
        ));
    }

    @Override
    public Map<String, Object> execute(UserPrincipal actor, String clientId, Map<String, Object> payload) {
        String itemId = required(payload, "mealFoodId");
        String targetId = required(payload, "targetFoodId");
        String sourceId = required(payload, "sourceFoodId");

        int changed = jdbc.update("""
            UPDATE meal_foods mf
            SET food_id = :target,
                total_calories = ROUND(tf.calories_per_serving * mf.servings),
                total_protein = COALESCE(tf.protein_per_serving, 0) * mf.servings,
                total_carbs = COALESCE(tf.carbs_per_serving, 0) * mf.servings,
                total_fats = COALESCE(tf.fats_per_serving, 0) * mf.servings,
                total_fiber = COALESCE(tf.fiber_per_serving, 0) * mf.servings,
                total_sugar = COALESCE(tf.sugar_per_serving, 0) * mf.servings,
                last_modified_date = CURRENT_TIMESTAMP,
                last_modified_by = :user
            FROM foods tf
            JOIN meals m ON m.id = mf.meal_id
            JOIN meal_plans mp ON mp.id = m.meal_plan_id
            WHERE tf.id = :target
              AND tf.active = true
              AND mf.id = :item
              AND mf.food_id = :source
              AND mp.client_id = :client
            """,
            new MapSqlParameterSource()
                .addValue("item", itemId)
                .addValue("target", targetId)
                .addValue("source", sourceId)
                .addValue("client", clientId)
                .addValue("user", actor.id())
        );

        if (changed != 1) {
            throw invalid("Não foi possível aplicar a substituição do alimento.");
        }

        return Map.of(
            "changed", true,
            "entity", "meal_food",
            "entityId", itemId
        );
    }

    @Override
    public Map<String, Object> snapshot(UserPrincipal actor, String clientId, Map<String, Object> payload) {
        return state(clientId, required(payload, "mealFoodId"));
    }

    @Override
    public Map<String, Object> rollback(
        UserPrincipal actor,
        String clientId,
        Map<String, Object> payload,
        Map<String, Object> beforeState,
        Map<String, Object> afterState
    ) {
        String itemId = required(payload, "mealFoodId");
        String sourceFoodId = requiredState(beforeState, "food_id");
        String currentFoodId = requiredState(afterState, "food_id");

        int changed = jdbc.update("""
            UPDATE meal_foods mf
            SET food_id = :source,
                total_calories = ROUND(sf.calories_per_serving * mf.servings),
                total_protein = COALESCE(sf.protein_per_serving, 0) * mf.servings,
                total_carbs = COALESCE(sf.carbs_per_serving, 0) * mf.servings,
                total_fats = COALESCE(sf.fats_per_serving, 0) * mf.servings,
                total_fiber = COALESCE(sf.fiber_per_serving, 0) * mf.servings,
                total_sugar = COALESCE(sf.sugar_per_serving, 0) * mf.servings,
                last_modified_date = CURRENT_TIMESTAMP,
                last_modified_by = :user
            FROM foods sf
            JOIN meals m ON m.id = mf.meal_id
            JOIN meal_plans mp ON mp.id = m.meal_plan_id
            WHERE sf.id = :source
              AND mf.id = :item
              AND mf.food_id = :current
              AND mp.client_id = :client
            """,
            new MapSqlParameterSource()
                .addValue("item", itemId)
                .addValue("source", sourceFoodId)
                .addValue("current", currentFoodId)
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
            SELECT mf.id,
                   mf.food_id,
                   mf.servings,
                   mf.total_calories,
                   mf.total_protein,
                   mf.total_carbs,
                   mf.total_fats,
                   mf.total_fiber,
                   mf.total_sugar
            FROM meal_foods mf
            JOIN meals m ON m.id = mf.meal_id
            JOIN meal_plans mp ON mp.id = m.meal_plan_id
            WHERE mf.id = :item
              AND mp.client_id = :client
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
