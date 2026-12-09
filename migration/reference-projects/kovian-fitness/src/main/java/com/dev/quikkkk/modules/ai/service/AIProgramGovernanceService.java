package com.dev.quikkkk.modules.ai.service;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.user.service.TrainerClientAccessPolicy;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class AIProgramGovernanceService {

    private final NamedParameterJdbcTemplate jdbc;
    private final KnowledgeSafetyService safety;
    private final TrainerClientAccessPolicy access;

    public AIProgramGovernanceService(
            NamedParameterJdbcTemplate jdbc,
            KnowledgeSafetyService safety,
            TrainerClientAccessPolicy access) {
        this.jdbc = jdbc;
        this.safety = safety;
        this.access = access;
    }

    @Transactional(readOnly = true)
    public boolean isAIProgramPublication(String planId) {
        return jdbc.queryForObject(
                "SELECT EXISTS(SELECT 1 FROM ai_recommendation_reviews WHERE publication_id=:plan AND recommendation_type='AI_WORKOUT_PROGRAM')",
                Map.of("plan", planId), Boolean.class);
    }

    @Transactional
    public void assertActivationAuthorized(String planId) {
        Map<String, Object> plan = loadPlan(planId);
        Map<String, Object> review = loadPublishedReview(planId);

        String reviewId = String.valueOf(review.get("id"));
        String clientId = String.valueOf(review.get("client_id"));
        String userId = SecurityUtils.getCurrentUserId();

        assertOperationalAccess(clientId);

        String reason = null;
        boolean authorized = false;
        String safetyHash = null;
        String recommendationHash = sha256(String.valueOf(review.get("content")));
        String planHash = fingerprintPlan(planId);

        try {
            if (!"APPROVED".equals(review.get("status"))
                    || !"AI_WORKOUT_PROGRAM".equals(review.get("recommendation_type"))
                    || review.get("publication_id") == null
                    || !planId.equals(String.valueOf(review.get("publication_id")))) {
                reason = "REVIEW_NOT_APPROVED_OR_PUBLICATION_MISMATCH";
                throw invalid();
            }

            Map<String, Object> publication = loadSnapshot(reviewId, "PUBLICATION");
            Map<String, Object> approval = loadSnapshot(reviewId, "APPROVAL");

            if (Boolean.TRUE.equals(publication.get("blocked"))
                    || Boolean.TRUE.equals(approval.get("blocked"))) {
                reason = "SAFETY_SNAPSHOT_BLOCKED";
                throw invalid();
            }

            if (!recommendationHash.equals(String.valueOf(publication.get("recommendation_hash")))
                    || !recommendationHash.equals(String.valueOf(approval.get("recommendation_hash")))) {
                reason = "RECOMMENDATION_HASH_MISMATCH";
                throw invalid();
            }

            KnowledgeSafetyService.CurrentStudentSafety current =
                    safety.evaluateCurrentStudent(clientId);
            KnowledgeSafetyService.SafetyDecision decision =
                    safety.decideForWorkoutGeneration(
                            current.condition(), current.population(), current.age());

            safetyHash = safetyHash(current, decision);
            safety.auditDecision(
                    clientId,
                    userId,
                    "AI_PROGRAM_ACTIVATION_RECHECK",
                    current.condition(),
                    current.population(),
                    current.age(),
                    decision);

            if (decision.blockGeneration()) {
                reason = "CURRENT_SAFETY_BLOCKED";
                throw invalid();
            }

            if (!safetyHash.equals(String.valueOf(publication.get("safety_hash")))
                    || !safetyHash.equals(String.valueOf(approval.get("safety_hash")))) {
                reason = "SAFETY_CONTEXT_STALE";
                throw invalid();
            }

            if (publication.get("plan_hash") == null
                    || !planHash.equals(String.valueOf(publication.get("plan_hash")))) {
                reason = "PLAN_CONTENT_CHANGED_AFTER_PUBLICATION";
                throw invalid();
            }

            authorized = true;
            jdbc.update("""
                INSERT INTO ai_program_governance_events(
                    id,plan_id,review_id,client_id,user_id,event_type,authorized,
                    reason,safety_hash,recommendation_hash,plan_hash
                ) VALUES(
                    :id,:plan,:review,:client,:user,:event,true,
                    :reason,:safety,:recommendation,:planHash
                )
                """,
                new MapSqlParameterSource()
                    .addValue("id", java.util.UUID.randomUUID().toString())
                    .addValue("plan", planId)
                    .addValue("review", reviewId)
                    .addValue("client", clientId)
                    .addValue("user", userId)
                    .addValue("event", "AI_PROGRAM_ACTIVATION_AUTHORIZED")
                    .addValue("reason", null)
                    .addValue("safety", safetyHash)
                    .addValue("recommendation", recommendationHash)
                    .addValue("planHash", planHash));
        } catch (BusinessException e) {
            if (!authorized) {
                jdbc.update("""
                    INSERT INTO ai_program_governance_events(
                        id,plan_id,review_id,client_id,user_id,event_type,authorized,
                        reason,safety_hash,recommendation_hash,plan_hash
                    ) VALUES(
                        :id,:plan,:review,:client,:user,:event,false,
                        :reason,:safety,:recommendation,:planHash
                    )
                    """,
                    new MapSqlParameterSource()
                        .addValue("id", java.util.UUID.randomUUID().toString())
                        .addValue("plan", planId)
                        .addValue("review", reviewId)
                        .addValue("client", clientId)
                        .addValue("user", userId)
                        .addValue("event", "AI_PROGRAM_ACTIVATION_BLOCKED")
                        .addValue("reason", reason == null ? "GOVERNANCE_VALIDATION_FAILED" : reason)
                        .addValue("safety", safetyHash)
                        .addValue("recommendation", recommendationHash)
                        .addValue("planHash", planHash));
            }
            throw e;
        }
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getTimeline(String planId) {
        Map<String, Object> plan = loadPlan(planId);
        Map<String, Object> review = loadPublishedReview(planId);
        assertOperationalAccess(String.valueOf(review.get("client_id")));
        return jdbc.queryForList("""
            SELECT id,plan_id,review_id,client_id,user_id,event_type,authorized,
                   reason,safety_hash,recommendation_hash,plan_hash,created_date
            FROM ai_program_governance_events
            WHERE plan_id=:plan
            ORDER BY created_date ASC
            """, Map.of("plan", planId));
    }

    public String fingerprintPlan(String planId) {
        StringBuilder canonical = new StringBuilder();
        Map<String, Object> plan = loadPlan(planId);
        canonical.append(value(plan.get("name"))).append('|')
                .append(value(plan.get("description"))).append('|')
                .append(value(plan.get("difficulty_level"))).append('|')
                .append(value(plan.get("duration_weeks"))).append('|')
                .append(value(plan.get("sessions_per_week"))).append('|');

        List<Map<String, Object>> nodes = jdbc.queryForList("""
            SELECT id,parent_id,node_type,name,description,order_index,week_number,session_number
            FROM workout_plan_nodes
            WHERE workout_plan_id=:plan
            ORDER BY node_type,week_number,session_number,order_index,id
            """, Map.of("plan", planId));

        for (Map<String, Object> node : nodes) {
            canonical.append("N|")
                    .append(value(node.get("id"))).append('|')
                    .append(value(node.get("parent_id"))).append('|')
                    .append(value(node.get("node_type"))).append('|')
                    .append(value(node.get("name"))).append('|')
                    .append(value(node.get("description"))).append('|')
                    .append(value(node.get("order_index"))).append('|')
                    .append(value(node.get("week_number"))).append('|')
                    .append(value(node.get("session_number"))).append('|');
        }

        List<Map<String, Object>> exercises = jdbc.queryForList("""
            SELECT w.id,w.exercise_id,w.structure_node_id,w.day_number,w.order_index,
                   w.sets,w.reps,w.min_reps,w.max_reps,w.duration_seconds,w.rest_seconds,
                   w.target_load_kg,w.target_rpe,w.target_rir,w.progression_value,
                   w.progression_strategy,w.tempo,w.technique,w.notes
            FROM workout_plan_exercises w
            WHERE w.workout_plan_id=:plan
            ORDER BY w.day_number,w.order_index,w.id
            """, Map.of("plan", planId));

        for (Map<String, Object> exercise : exercises) {
            canonical.append("E|");
            exercise.values().forEach(v -> canonical.append(value(v)).append('|'));
        }

        return sha256(canonical.toString());
    }

    private Map<String, Object> loadPlan(String planId) {
        return jdbc.queryForMap("""
            SELECT id,name,description,difficulty_level,duration_weeks,sessions_per_week,
                   active,is_template,trainer_id
            FROM workout_plans
            WHERE id=:plan
            """, Map.of("plan", planId));
    }

    private Map<String, Object> loadPublishedReview(String planId) {
        try {
            return jdbc.queryForMap("""
                SELECT id,client_id,status,recommendation_type,content,publication_id
                FROM ai_recommendation_reviews
                WHERE publication_id=:plan
                """, Map.of("plan", planId));
        } catch (org.springframework.dao.EmptyResultDataAccessException e) {
            throw invalid();
        }
    }

    private Map<String, Object> loadSnapshot(String reviewId, String phase) {
        try {
            return jdbc.queryForMap("""
                SELECT blocked,recommendation_hash,safety_hash,plan_hash
                FROM ai_program_publication_safety_snapshots
                WHERE review_id=:review AND phase=:phase
                """, Map.of("review", reviewId, "phase", phase));
        } catch (org.springframework.dao.EmptyResultDataAccessException e) {
            throw invalid();
        }
    }

    private void assertOperationalAccess(String clientId) {
        if (SecurityUtils.isAdmin()) return;
        if (SecurityUtils.isTrainer()
                && access.hasOperationalAccess(SecurityUtils.getCurrentUserId(), clientId)) return;
        throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.FORBIDDEN_ACCESS);
    }

    private String safetyHash(
            KnowledgeSafetyService.CurrentStudentSafety context,
            KnowledgeSafetyService.SafetyDecision decision) {
        return sha256(
                String.valueOf(context.condition()) + "|" +
                context.population() + "|" +
                context.age() + "|" +
                decision.auditContext());
    }

    private BusinessException invalid() {
        return new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.INVALID_REQUEST);
    }

    private String value(Object value) {
        return value == null ? "" : String.valueOf(value).trim().toLowerCase(Locale.ROOT);
    }

    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder out = new StringBuilder();
            for (byte b : bytes) out.append(String.format("%02x", b));
            return out.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
