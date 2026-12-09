package com.dev.quikkkk.modules.nutrition.service;

import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.user.service.TrainerClientAccessPolicy;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class NutritionJourneyService {
    private final NamedParameterJdbcTemplate jdbc;
    private final TrainerClientAccessPolicy accessPolicy;

    @Transactional
    public Map<String, Object> savePreferences(UserPrincipal principal, String clientId, Map<String, Object> request) {
        authorize(principal, clientId);
        String id;
        try {
            id = jdbc.queryForObject("SELECT id FROM nutrition_preferences WHERE client_id=:client",
                    Map.of("client", clientId), String.class);
        } catch (Exception ignored) {
            id = null;
        }

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("client", clientId)
                .addValue("dietaryPattern", text(request, "dietaryPattern"))
                .addValue("restrictions", text(request, "restrictions"))
                .addValue("allergies", text(request, "allergies"))
                .addValue("dislikedFoods", text(request, "dislikedFoods"))
                .addValue("preferredFoods", text(request, "preferredFoods"))
                .addValue("cookingLevel", text(request, "cookingLevel"))
                .addValue("budgetLevel", text(request, "budgetLevel"))
                .addValue("mealsPerDay", number(request, "mealsPerDay"))
                .addValue("notes", text(request, "notes"));

        if (id == null) {
            id = UUID.randomUUID().toString();
            params.addValue("id", id);
            jdbc.update("""
                INSERT INTO nutrition_preferences
                (id,client_id,dietary_pattern,restrictions,allergies,disliked_foods,preferred_foods,
                 cooking_level,budget_level,meals_per_day,notes)
                VALUES(:id,:client,:dietaryPattern,:restrictions,:allergies,:dislikedFoods,:preferredFoods,
                       :cookingLevel,:budgetLevel,:mealsPerDay,:notes)
                """, params);
        } else {
            params.addValue("id", id);
            jdbc.update("""
                UPDATE nutrition_preferences
                SET dietary_pattern=:dietaryPattern,restrictions=:restrictions,allergies=:allergies,
                    disliked_foods=:dislikedFoods,preferred_foods=:preferredFoods,cooking_level=:cookingLevel,
                    budget_level=:budgetLevel,meals_per_day=:mealsPerDay,notes=:notes,
                    last_modified_date=CURRENT_TIMESTAMP
                WHERE id=:id AND client_id=:client
                """, params);
        }
        return getPreferences(principal, clientId);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getPreferences(UserPrincipal principal, String clientId) {
        authorize(principal, clientId);
        try {
            return jdbc.queryForMap("""
                SELECT id,client_id clientId,dietary_pattern dietaryPattern,restrictions,allergies,
                       disliked_foods dislikedFoods,preferred_foods preferredFoods,cooking_level cookingLevel,
                       budget_level budgetLevel,meals_per_day mealsPerDay,notes,
                       created_date createdDate,last_modified_date lastModifiedDate
                FROM nutrition_preferences WHERE client_id=:client
                """, Map.of("client", clientId));
        } catch (Exception ignored) {
            return Map.of("clientId", clientId);
        }
    }

    @Transactional
    public Map<String, Object> generateShoppingList(UserPrincipal principal, String clientId, String mealPlanId) {
        authorize(principal, clientId);
        jdbc.queryForObject("SELECT id FROM meal_plans WHERE id=:plan AND client_id=:client",
                Map.of("plan", mealPlanId, "client", clientId), String.class);

        String listId;
        try {
            listId = jdbc.queryForObject(
                    "SELECT id FROM nutrition_shopping_lists WHERE client_id=:client AND meal_plan_id=:plan",
                    Map.of("client", clientId, "plan", mealPlanId), String.class);
        } catch (Exception ignored) {
            listId = UUID.randomUUID().toString();
            jdbc.update("INSERT INTO nutrition_shopping_lists(id,client_id,meal_plan_id) VALUES(:id,:client,:plan)",
                    Map.of("id", listId, "client", clientId, "plan", mealPlanId));
        }

        jdbc.update("DELETE FROM nutrition_shopping_items WHERE shopping_list_id=:list", Map.of("list", listId));
        jdbc.update("""
            INSERT INTO nutrition_shopping_items(id,shopping_list_id,food_id,servings,serving_size,serving_unit)
            SELECT md5(random()::text || clock_timestamp()::text || mf.food_id),
                   :list,mf.food_id,SUM(mf.servings),MAX(f.serving_size),MAX(f.serving_unit)
            FROM meal_foods mf
            JOIN meals m ON m.id=mf.meal_id
            JOIN foods f ON f.id=mf.food_id
            WHERE m.meal_plan_id=:plan
            GROUP BY mf.food_id
            """, Map.of("list", listId, "plan", mealPlanId));

        return getShoppingList(principal, clientId, listId);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getShoppingList(UserPrincipal principal, String clientId, String listId) {
        authorize(principal, clientId);
        Map<String,Object> list = jdbc.queryForMap("""
            SELECT id,meal_plan_id mealPlanId,generated_date generatedDate,completed
            FROM nutrition_shopping_lists WHERE id=:id AND client_id=:client
            """, Map.of("id", listId, "client", clientId));
        List<Map<String,Object>> items = jdbc.queryForList("""
            SELECT i.id,i.food_id foodId,f.name,f.brand,i.servings,i.serving_size servingSize,
                   i.serving_unit servingUnit,i.checked
            FROM nutrition_shopping_items i JOIN foods f ON f.id=i.food_id
            WHERE i.shopping_list_id=:list ORDER BY f.name
            """, Map.of("list", listId));
        return Map.of("list", list, "items", items);
    }

    @Transactional
    public Map<String,Object> toggleShoppingItem(UserPrincipal principal, String clientId, String itemId, boolean checked) {
        authorize(principal, clientId);
        int updated = jdbc.update("""
            UPDATE nutrition_shopping_items i SET checked=:checked
            WHERE i.id=:item AND EXISTS (
              SELECT 1 FROM nutrition_shopping_lists l
              WHERE l.id=i.shopping_list_id AND l.client_id=:client
            )
            """, Map.of("checked", checked, "item", itemId, "client", clientId));
        if (updated == 0) throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);
        return Map.of("id", itemId, "checked", checked);
    }

    @Transactional
    public Map<String,Object> saveFeedback(UserPrincipal principal, String clientId, String mealPlanId, Map<String,Object> request) {
        authorize(principal, clientId);
        jdbc.queryForObject("SELECT id FROM meal_plans WHERE id=:plan AND client_id=:client",
                Map.of("plan", mealPlanId, "client", clientId), String.class);
        jdbc.update("""
            INSERT INTO nutrition_plan_feedback
            (id,meal_plan_id,client_id,adherence_percent,appetite_score,energy_score,difficulty_score,comment)
            VALUES(:id,:plan,:client,:adherence,:appetite,:energy,:difficulty,:comment)
            """, new MapSqlParameterSource()
                .addValue("id", UUID.randomUUID().toString())
                .addValue("plan", mealPlanId)
                .addValue("client", clientId)
                .addValue("adherence", decimal(request, "adherencePercent"))
                .addValue("appetite", integer(request, "appetiteScore"))
                .addValue("energy", integer(request, "energyScore"))
                .addValue("difficulty", integer(request, "difficultyScore"))
                .addValue("comment", text(request, "comment")));
        return Map.of("status", "recorded", "mealPlanId", mealPlanId);
    }

    @Transactional(readOnly = true)
    public Map<String,Object> adherence(UserPrincipal principal, String clientId, int days) {
        authorize(principal, clientId);
        int safeDays = Math.max(7, Math.min(days, 90));
        Map<String,Object> summary = jdbc.queryForMap("""
            SELECT COUNT(m.id) totalMeals,
                   COUNT(m.id) FILTER(WHERE m.completed) completedMeals,
                   COALESCE(SUM(m.calories) FILTER(WHERE m.completed),0) completedCalories,
                   COALESCE(SUM(m.calories),0) plannedCalories
            FROM meals m JOIN meal_plans p ON p.id=m.meal_plan_id
            WHERE p.client_id=:client AND p.plan_date>=CURRENT_DATE-:days
            """, Map.of("client", clientId, "days", safeDays));
        double total = ((Number)summary.get("totalMeals")).doubleValue();
        double completed = ((Number)summary.get("completedMeals")).doubleValue();
        double percent = total == 0 ? 0 : Math.round(completed * 10000.0 / total) / 100.0;
        List<Map<String,Object>> daily = jdbc.queryForList("""
            SELECT p.plan_date date,COUNT(m.id) meals,COUNT(m.id) FILTER(WHERE m.completed) completed,
                   COALESCE(SUM(m.calories),0) plannedCalories,
                   COALESCE(SUM(m.calories) FILTER(WHERE m.completed),0) completedCalories
            FROM meal_plans p LEFT JOIN meals m ON m.meal_plan_id=p.id
            WHERE p.client_id=:client AND p.plan_date>=CURRENT_DATE-:days
            GROUP BY p.plan_date ORDER BY p.plan_date DESC
            """, Map.of("client", clientId, "days", safeDays));
        return Map.of("days", safeDays, "adherencePercent", percent, "summary", summary, "daily", daily);
    }

    public String clientIdForPrincipal(UserPrincipal principal) {
        try {
            return jdbc.queryForObject("SELECT id FROM client_profiles WHERE user_id=:uid AND active=true",
                    Map.of("uid", principal.id()), String.class);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);
        }
    }

    private void authorize(UserPrincipal principal, String clientId) {
        if (principal == null || clientId == null || clientId.isBlank()) {
            throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);
        }
        if (principal.roles().contains("CLIENT")) {
            if (!clientId.equals(clientIdForPrincipal(principal))) {
                throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);
            }
            return;
        }
        if (!accessPolicy.hasAccess(principal, clientId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);
        }
    }

    private String text(Map<String,Object> map,String key) {
        Object value=map.get(key);
        return value == null ? null : String.valueOf(value).trim();
    }

    private Integer number(Map<String,Object> map,String key) {
        Object value=map.get(key);
        return value == null ? null : ((Number)value).intValue();
    }

    private Double decimal(Map<String,Object> map,String key) {
        Object value=map.get(key);
        return value == null ? null : ((Number)value).doubleValue();
    }

    private Integer integer(Map<String,Object> map,String key) {
        return number(map,key);
    }
}
