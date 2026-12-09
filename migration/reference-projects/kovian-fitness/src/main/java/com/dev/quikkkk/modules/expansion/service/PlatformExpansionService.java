package com.dev.quikkkk.modules.expansion.service;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.security.UserPrincipal;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.regex.Pattern;

@Service
public class PlatformExpansionService {
    private static final Pattern SAFE = Pattern.compile("[a-z_]+");
    private final NamedParameterJdbcTemplate jdbc;

    private enum Scope { TRAINER, CLIENT, USER, PUBLIC }
    private record Resource(String table, Scope scope, Set<String> writable, Set<String> readable) {}

    private static final Map<String, Resource> RESOURCES = Map.ofEntries(
        Map.entry("leads", r("growth_leads", Scope.TRAINER, Set.of("name","email","phone","source","status","estimated_value","next_action_at","notes"), Set.of("*"))),
        Map.entry("public-profile", r("public_trainer_profiles", Scope.TRAINER, Set.of("slug","headline","bio","specialties","published","contact_url"), Set.of("*"))),
        Map.entry("posts", r("community_posts", Scope.TRAINER, Set.of("content","visibility"), Set.of("*"))),
        Map.entry("comments", r("community_comments", Scope.USER, Set.of("post_id","content"), Set.of("*"))),
        Map.entry("challenges", r("challenges", Scope.TRAINER, Set.of("name","description","starts_at","ends_at","points","active"), Set.of("*"))),
        Map.entry("challenge-participants", r("challenge_participants", Scope.CLIENT, Set.of("challenge_id"), Set.of("*"))),
        Map.entry("running-plans", r("running_plans", Scope.TRAINER, Set.of("client_id","name","goal_type","target_distance_km","target_time_seconds","target_date","active"), Set.of("*"))),
        Map.entry("running-sessions", r("running_sessions", Scope.CLIENT, Set.of(), Set.of("*"))),
        Map.entry("retention-alerts", r("retention_alerts", Scope.TRAINER, Set.of("client_id","alert_type","severity","score","reason","resolved","resolved_at"), Set.of("*"))),
        Map.entry("digital-products", r("digital_products", Scope.TRAINER, Set.of("name","description","product_type","price","active"), Set.of("*"))),
        Map.entry("courses", r("courses", Scope.TRAINER, Set.of("product_id","title","description","published"), Set.of("*"))),
        Map.entry("course-lessons", r("course_lessons", Scope.TRAINER, Set.of("course_id","title","content","position","published"), Set.of("*"))),
        Map.entry("benefits", r("client_benefits", Scope.TRAINER, Set.of("name","description","partner_name","active"), Set.of("*"))),
        Map.entry("expenses", r("business_expenses", Scope.TRAINER, Set.of("description","category","amount","due_date","paid_at","status"), Set.of("*"))),
        Map.entry("inventory", r("inventory_products", Scope.TRAINER, Set.of("name","sku","minimum_quantity","unit_price","active"), Set.of("*"))),
        Map.entry("team-roles", r("team_roles_permissions", Scope.TRAINER, Set.of("role_name","permissions"), Set.of("*"))),
        Map.entry("team-members", r("team_members", Scope.TRAINER, Set.of("user_id","role_id","active","commission_rate"), Set.of("*"))),
        Map.entry("checkins", r("client_checkins", Scope.CLIENT, Set.of(), Set.of("*"))),
        Map.entry("extra-workouts", r("client_extra_workouts", Scope.CLIENT, Set.of("workout_plan_id","scheduled_at","status","notes"), Set.of("*"))),
        Map.entry("documents", r("client_documents", Scope.CLIENT, Set.of("file_name","content_type","storage_key","category"), Set.of("*"))),
        Map.entry("wearables", r("wearable_integrations", Scope.USER, Set.of("provider","external_account_id","enabled","last_synced_at"), Set.of("*"))),
        Map.entry("wearable-metrics", r("wearable_metrics", Scope.USER, Set.of(), Set.of("*"))),
        Map.entry("sales-stages", r("sales_funnel_stages", Scope.TRAINER, Set.of("name","position","probability","active"), Set.of("*"))),
        Map.entry("social-templates", r("social_content_templates", Scope.TRAINER, Set.of("title","content","platform","active"), Set.of("*"))),
        Map.entry("streaks", r("client_streaks", Scope.CLIENT, Set.of(), Set.of("*"))),
        Map.entry("workout-presets", r("workout_presets", Scope.TRAINER, Set.of("name","description","visibility","payload"), Set.of("*"))),
        Map.entry("gamification-accounts", r("gamification_accounts", Scope.CLIENT, Set.of(), Set.of("*"))),
        Map.entry("gamification-events", r("gamification_events", Scope.CLIENT, Set.of(), Set.of("*"))),
        Map.entry("product-purchases", r("product_purchases", Scope.USER, Set.of(), Set.of("*"))),
        Map.entry("billing-schedules", r("billing_schedules", Scope.USER, Set.of("membership_id","amount","currency","interval_unit","interval_count","next_charge_at","status","provider","provider_subscription_id"), Set.of("*"))),
        Map.entry("billing-attempts", r("billing_attempts", Scope.USER, Set.of("schedule_id","idempotency_key","amount","status","provider_reference","next_retry_at","failure_reason"), Set.of("*"))),
        Map.entry("benefit-redemptions", r("benefit_redemptions", Scope.CLIENT, Set.of("benefit_id","code"), Set.of("*"))),
        Map.entry("lead-stage-history", r("lead_stage_history", Scope.TRAINER, Set.of("lead_id","stage_id","entered_at","exited_at"), Set.of("*"))),
        Map.entry("inventory-movements", r("inventory_movements", Scope.TRAINER, Set.of("reference_id"), Set.of("*"))),
        Map.entry("business-units", r("business_units", Scope.USER, Set.of("name","timezone","active"), Set.of("*")))
    );

    private static Resource r(String table, Scope scope, Set<String> writable, Set<String> readable) {
        return new Resource(table, scope, writable, readable);
    }

    public PlatformExpansionService(NamedParameterJdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Transactional(readOnly = true)
    public List<Map<String,Object>> list(String resource, UserPrincipal principal, int page, int size) {
        Resource r = resource(resource);
        int safePage = Math.max(page, 0), safeSize = Math.min(Math.max(size, 1), 100);
        String where = ownership(r, principal);
        if (r.scope == Scope.PUBLIC) where = "TRUE";
        String sql = "SELECT * FROM " + r.table + " WHERE " + where + " ORDER BY created_date DESC NULLS LAST, id DESC LIMIT :limit OFFSET :offset";
        var params = new MapSqlParameterSource().addValue("limit", safeSize).addValue("offset", safePage * safeSize);
        params.addValue("current_uid", principal.id());
        return jdbc.queryForList(sql, params);
    }

    @Transactional
    public Map<String,Object> create(String resource, UserPrincipal principal, Map<String,Object> input) {
        Resource r = resource(resource);
        Map<String,Object> values = new LinkedHashMap<>();
        input.forEach((k,v) -> { if (r.writable.contains(k)) values.put(k,v); });
        if (principal.roles().contains("ADMIN")) {
            if (r.scope == Scope.TRAINER && input.containsKey("trainer_id")) values.put("trainer_id", input.get("trainer_id"));
            if (r.scope == Scope.CLIENT && input.containsKey("client_id")) values.put("client_id", input.get("client_id"));
        }
        if (values.isEmpty()) throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);
        String id = UUID.randomUUID().toString();
        values.put("id", id);
        addOwner(r, principal, values);
        String columns = String.join(",", values.keySet());
        String params = values.keySet().stream().map(k -> ":" + k).reduce((a,b)->a+","+b).orElseThrow();
        String sql = "INSERT INTO " + r.table + " (" + columns + ") VALUES (" + params + ") RETURNING *";
        try {
            return jdbc.queryForMap(sql, new MapSqlParameterSource(values));
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);
        }
    }

    @Transactional
    public Map<String,Object> update(String resource, String id, UserPrincipal principal, Map<String,Object> input) {
        Resource r = resource(resource);
        Map<String,Object> values = new LinkedHashMap<>();
        input.forEach((k,v) -> { if (r.writable.contains(k)) values.put(k,v); });
        if (values.isEmpty()) throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);
        List<String> assignments = values.keySet().stream().map(k -> k + "=:" + k).toList();
        MapSqlParameterSource p = new MapSqlParameterSource(values).addValue("id", id).addValue("current_uid", principal.id());
        String sql = "UPDATE " + r.table + " SET " + String.join(",", assignments) + " WHERE id=:id AND " + ownership(r, principal) + " RETURNING *";
        try {
            return jdbc.queryForMap(sql, p);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);
        }
    }

    @Transactional
    public void delete(String resource, String id, UserPrincipal principal) {
        Resource r = resource(resource);
        String sql = "DELETE FROM " + r.table + " WHERE id=:id AND " + ownership(r, principal);
        int count = jdbc.update(sql, new MapSqlParameterSource().addValue("id", id).addValue("current_uid", principal.id()));
        if (count == 0) throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);
    }

    private Resource resource(String key) {
        Resource r = RESOURCES.get(key);
        if (r == null || !SAFE.matcher(r.table).matches()) throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);
        return r;
    }

    private void addOwner(Resource r, UserPrincipal p, Map<String,Object> values) {
        if (r.scope == Scope.TRAINER && !values.containsKey("trainer_id")) {
            String id = jdbc.queryForObject("SELECT id FROM trainer_profiles WHERE user_id=:uid", Map.of("uid",p.id()), String.class);
            values.put("trainer_id", id);
        } else if (r.scope == Scope.CLIENT && !values.containsKey("client_id")) {
            String id = jdbc.queryForObject("SELECT id FROM client_profiles WHERE user_id=:uid", Map.of("uid",p.id()), String.class);
            values.put("client_id", id);
        } else if (r.scope == Scope.USER) values.put("user_id", p.id());
    }

    private String ownership(Resource r, UserPrincipal p) {
        if (p.roles().contains("ADMIN")) return "TRUE";
        return switch (r.scope) {
            case TRAINER -> "trainer_id=(SELECT id FROM trainer_profiles WHERE user_id=:current_uid)";
            case CLIENT -> "client_id=(SELECT id FROM client_profiles WHERE user_id=:current_uid)";
            case USER -> "user_id=:current_uid";
            case PUBLIC -> "TRUE";
        };
    }
}
