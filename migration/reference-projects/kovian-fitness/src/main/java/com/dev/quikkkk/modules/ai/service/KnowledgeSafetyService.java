package com.dev.quikkkk.modules.ai.service;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class KnowledgeSafetyService {
    private final NamedParameterJdbcTemplate jdbc;

    public KnowledgeSafetyService(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> evaluate(String condition, String population, Integer age) {
        String normalized = condition == null || condition.isBlank() ? null : condition.trim();

        MapSqlParameterSource parameters = new MapSqlParameterSource()
                .addValue("condition", normalized)
                .addValue("population", population == null || population.isBlank() ? null : population.trim())
                .addValue("age", age);

        return jdbc.query("""
            SELECT id, condition, population_type, rule_type, severity, rule, action, referral_required
            FROM knowledge_safety_rules
            WHERE active = true
              AND (condition IS NULL OR (:condition IS NOT NULL AND lower(:condition) LIKE '%' || lower(condition) || '%'))
              AND (population_type IS NULL OR :population IS NULL OR population_type ILIKE '%' || :population || '%')
              AND (age_min IS NULL OR :age IS NULL OR :age >= age_min)
              AND (age_max IS NULL OR :age IS NULL OR :age <= age_max)
            ORDER BY CASE severity
                WHEN 'CRITICAL' THEN 4
                WHEN 'HIGH' THEN 3
                WHEN 'MEDIUM' THEN 2
                ELSE 1
            END DESC
            """, parameters, (rs, rowNum) -> {
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("id", rs.getObject("id"));
            result.put("condition", rs.getString("condition"));
            result.put("populationType", rs.getString("population_type"));
            result.put("ruleType", rs.getString("rule_type"));
            result.put("severity", rs.getString("severity"));
            result.put("rule", rs.getString("rule"));
            result.put("action", rs.getString("action"));
            result.put("referralRequired", rs.getBoolean("referral_required"));
            return result;
        });
    }

    public SafetyDecision decideForWorkoutGeneration(String condition, String population, Integer age) {
        List<Map<String, Object>> rules = evaluate(condition, population, age);

        if (rules.isEmpty()) {
            return SafetyDecision.allow();
        }

        boolean referralRequired = rules.stream()
                .anyMatch(rule -> Boolean.TRUE.equals(rule.get("referralRequired")));

        boolean criticalOrStop = rules.stream()
                .anyMatch(rule ->
                        "CRITICAL".equalsIgnoreCase(String.valueOf(rule.get("severity")))
                                || "STOP_AND_REVIEW".equalsIgnoreCase(String.valueOf(rule.get("ruleType"))));

        boolean blockGeneration = referralRequired || criticalOrStop;

        String message = blockGeneration
                ? "A geração prescritiva foi bloqueada pelo mecanismo de segurança. O contexto informado exige revisão profissional"
                    + (referralRequired ? " e/ou encaminhamento adequado" : "")
                    + " antes de gerar uma recomendação contextual."
                : "O contexto possui regras de segurança que devem permanecer no contexto da revisão humana.";

        return new SafetyDecision(
                blockGeneration,
                referralRequired,
                criticalOrStop,
                message,
                buildAuditContext(condition, population, age, rules),
                rules.size()
        );
    }

    public CurrentStudentSafety evaluateCurrentStudent(String clientId) {
        Map<String, Object> client = jdbc.queryForMap("""
            SELECT birth_date, minor
            FROM client_profiles
            WHERE id=:client
            """, Map.of("client", clientId));

        java.time.LocalDate birth = (java.time.LocalDate) client.get("birth_date");
        Integer age = birth == null ? null : java.time.Period.between(birth, java.time.LocalDate.now()).getYears();
        boolean minor = Boolean.TRUE.equals(client.get("minor"));
        String population = minor || (age != null && age < 18) ? "MINOR" : "ADULT";

        List<Map<String, Object>> assessments = jdbc.queryForList("""
            SELECT anamnesis_notes,posture_notes,posture_front_notes,
                   posture_side_notes,posture_back_notes,neuromotor_notes
            FROM fitness_assessments
            WHERE client_id=:client
            ORDER BY assessment_date DESC,id DESC
            LIMIT 1
            """, Map.of("client", clientId));

        if (assessments.isEmpty()) {
            return new CurrentStudentSafety(null, population, age);
        }

        Map<String, Object> assessment = assessments.get(0);
        java.util.List<String> parts = new java.util.ArrayList<>();
        addSafetyText(parts, assessment.get("anamnesis_notes"));
        addSafetyText(parts, assessment.get("posture_notes"));
        addSafetyText(parts, assessment.get("posture_front_notes"));
        addSafetyText(parts, assessment.get("posture_side_notes"));
        addSafetyText(parts, assessment.get("posture_back_notes"));
        addSafetyText(parts, assessment.get("neuromotor_notes"));

        return new CurrentStudentSafety(
                parts.isEmpty() ? null : String.join(" | ", parts),
                population,
                age
        );
    }

    private void addSafetyText(java.util.List<String> parts, Object value) {
        if (value != null && !String.valueOf(value).isBlank()) {
            parts.add(String.valueOf(value).trim());
        }
    }

    public record CurrentStudentSafety(String condition, String population, Integer age) {}

    public void auditDecision(String clientId, String userId, String decisionType, String condition, String population, Integer age, SafetyDecision decision) {
        jdbc.update("""
            INSERT INTO ai_safety_decisions(
                id, client_id, user_id, decision_type, condition_context, population_context,
                age_context, blocked, referral_required, critical_or_stop, matched_rule_count,
                audit_context, created_date
            ) VALUES (
                :id, :clientId, :userId, :decisionType, :condition, :population,
                :age, :blocked, :referral, :critical, :matchedRules, :auditContext, CURRENT_TIMESTAMP
            )
            """,
            new MapSqlParameterSource()
                    .addValue("id", java.util.UUID.randomUUID().toString())
                    .addValue("clientId", blankToNull(clientId))
                    .addValue("userId", blankToNull(userId))
                    .addValue("decisionType", required(decisionType))
                    .addValue("condition", blankToNull(condition))
                    .addValue("population", blankToNull(population))
                    .addValue("age", age)
                    .addValue("blocked", decision.blockGeneration())
                    .addValue("referral", decision.referralRequired())
                    .addValue("critical", decision.criticalOrStop())
                    .addValue("matchedRules", decision.matchedRuleCount())
                    .addValue("auditContext", decision.auditContext()));
    }

    public List<Map<String, Object>> auditHistory(String clientId, String decisionType, int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 100));
        return jdbc.query("""
            SELECT id, client_id, user_id, decision_type, condition_context, population_context,
                   age_context, blocked, referral_required, critical_or_stop, matched_rule_count,
                   audit_context, created_date
            FROM ai_safety_decisions
            WHERE (:clientId IS NULL OR client_id = :clientId)
              AND (:decisionType IS NULL OR decision_type = :decisionType)
            ORDER BY created_date DESC
            LIMIT :limit
            """,
            new MapSqlParameterSource()
                    .addValue("clientId", blankToNull(clientId))
                    .addValue("decisionType", blankToNull(decisionType))
                    .addValue("limit", safeLimit),
            (rs, rowNum) -> {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", rs.getObject("id"));
                row.put("clientId", rs.getString("client_id"));
                row.put("userId", rs.getString("user_id"));
                row.put("decisionType", rs.getString("decision_type"));
                row.put("condition", rs.getString("condition_context"));
                row.put("population", rs.getString("population_context"));
                row.put("age", rs.getObject("age_context"));
                row.put("blocked", rs.getBoolean("blocked"));
                row.put("referralRequired", rs.getBoolean("referral_required"));
                row.put("criticalOrStop", rs.getBoolean("critical_or_stop"));
                row.put("matchedRuleCount", rs.getInt("matched_rule_count"));
                row.put("auditContext", rs.getString("audit_context"));
                row.put("createdDate", rs.getTimestamp("created_date"));
                return row;
            });
    }

    public String buildSafetyContext(String condition, String population, Integer age) {
        List<Map<String, Object>> rules = evaluate(condition, population, age);
        if (rules.isEmpty()) {
            return "Nenhuma regra de segurança específica foi recuperada para o contexto informado.";
        }

        StringBuilder out = new StringBuilder("REGRAS DE SEGURANÇA RECUPERADAS:");
        for (Map<String, Object> rule : rules) {
            out.append("\n- severidade=").append(rule.get("severity"))
                    .append("; tipo=").append(rule.get("ruleType"))
                    .append("; regra=").append(rule.get("rule"))
                    .append("; ação=").append(rule.get("action"))
                    .append("; encaminhamento=").append(rule.get("referralRequired"));
        }
        return out.toString();
    }

    private String buildAuditContext(
            String condition,
            String population,
            Integer age,
            List<Map<String, Object>> rules
    ) {
        StringBuilder audit = new StringBuilder("AI_SAFETY_DECISION")
                .append("; condition=").append(value(condition))
                .append("; population=").append(value(population))
                .append("; age=").append(age == null ? "unknown" : age)
                .append("; rules=");

        for (int i = 0; i < rules.size(); i++) {
            if (i > 0) {
                audit.append("|");
            }

            Map<String, Object> rule = rules.get(i);
            audit.append(rule.get("id"))
                    .append(":")
                    .append(rule.get("severity"))
                    .append(":")
                    .append(rule.get("ruleType"))
                    .append(":referral=")
                    .append(rule.get("referralRequired"));
        }

        return audit.toString();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String required(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("decisionType is required");
        }
        return value.trim();
    }

    private String value(String value) {
        return value == null || value.isBlank() ? "unknown" : value.trim();
    }

    public record SafetyDecision(
            boolean blockGeneration,
            boolean referralRequired,
            boolean criticalOrStop,
            String message,
            String auditContext,
            int matchedRuleCount
    ) {
        public static SafetyDecision allow() {
            return new SafetyDecision(
                    false,
                    false,
                    false,
                    "",
                    "AI_SAFETY_DECISION; rules=none",
                    0
            );
        }
    }
}
