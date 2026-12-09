package com.kovian.api.trainer;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service orchestrating the mandatory human trainer approval workflow for AI recommendations.
 *
 * <p>ABSOLUTE INVARIANT: AI recommendations are never applied automatically.
 * Every action requires explicit trainer authentication, role verification, and audit trail.
 */
@Service
public class TrainerRecommendationService {
    private static final Logger log = LoggerFactory.getLogger(TrainerRecommendationService.class);

    private final JdbcTemplate jdbcTemplate;

    public TrainerRecommendationService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public record RecommendationItem(
        UUID id,
        UUID tenantId,
        UUID customerId,
        String customerName,
        UUID assessmentId,
        UUID checkinId,
        String currentWorkoutSummary,
        String problemOpportunity,
        String evidence,
        String suggestion,
        String rationale,
        String expectedBenefit,
        String risksLimitations,
        String confidenceLevel,
        String status,
        String editedSuggestion,
        String rejectionReason,
        UUID reviewedByMembershipId,
        Instant reviewedAt,
        Instant appliedAt,
        Instant createdAt
    ) {}

    @Transactional
    public RecommendationItem createPendingRecommendation(
        UUID tenantId,
        UUID customerId,
        UUID assessmentId,
        UUID checkinId,
        KovianAiPhysicalEvolutionService.AiTrainingRecommendationDraft draft
    ) {
        Objects.requireNonNull(tenantId, "tenantId is required");
        Objects.requireNonNull(customerId, "customerId is required");
        Objects.requireNonNull(draft, "draft is required");

        UUID id = UUID.randomUUID();
        Instant now = Instant.now();

        jdbcTemplate.update("""
            INSERT INTO public.trainer_ai_recommendations (
                id, tenant_id, customer_id, assessment_id, checkin_id,
                current_workout_summary, problem_opportunity, evidence, suggestion,
                rationale, expected_benefit, risks_limitations, confidence_level,
                status, created_at, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'PENDING', now(), now())
            """,
            id, tenantId, customerId, assessmentId, checkinId,
            draft.currentWorkoutSummary(), draft.problemOpportunity(), draft.evidence(),
            draft.suggestion(), draft.rationale(), draft.expectedBenefit(),
            draft.risksLimitations(), draft.confidenceLevel()
        );

        log.info("Created PENDING AI recommendation {} for customer {}", id, customerId);
        return findById(tenantId, id);
    }

    @Transactional
    public RecommendationItem approve(UUID tenantId, UUID recommendationId, UUID membershipId) {
        RecommendationItem current = findById(tenantId, recommendationId);
        if (!"PENDING".equalsIgnoreCase(current.status())) {
            throw new IllegalStateException("Apenas recomendações PENDING podem ser aprovadas. Status atual: " + current.status());
        }

        int rows = jdbcTemplate.update("""
            UPDATE public.trainer_ai_recommendations
               SET status = 'APPROVED',
                   reviewed_by_membership_id = ?,
                   reviewed_at = now(),
                   updated_at = now()
             WHERE id = ? AND tenant_id = ? AND status = 'PENDING'
            """,
            membershipId, recommendationId, tenantId
        );
        if (rows != 1) {
            throw new IllegalStateException("A recomendação não está mais pendente ou foi decidida concorrentemente.");
        }

        log.info("Recommendation {} APPROVED by membership {}", recommendationId, membershipId);
        return findById(tenantId, recommendationId);
    }

    @Transactional
    public RecommendationItem editAndApprove(
        UUID tenantId,
        UUID recommendationId,
        String editedSuggestion,
        UUID membershipId
    ) {
        if (editedSuggestion == null || editedSuggestion.isBlank()) {
            throw new IllegalArgumentException("A sugestão editada não pode ser vazia.");
        }
        RecommendationItem current = findById(tenantId, recommendationId);
        if (!"PENDING".equalsIgnoreCase(current.status())) {
            throw new IllegalStateException("Apenas recomendações PENDING podem ser editadas e aprovadas. Status atual: " + current.status());
        }

        int rows = jdbcTemplate.update("""
            UPDATE public.trainer_ai_recommendations
               SET status = 'EDITED_AND_APPROVED',
                   edited_suggestion = ?,
                   reviewed_by_membership_id = ?,
                   reviewed_at = now(),
                   updated_at = now()
             WHERE id = ? AND tenant_id = ? AND status = 'PENDING'
            """,
            editedSuggestion.trim(), membershipId, recommendationId, tenantId
        );
        if (rows != 1) {
            throw new IllegalStateException("A recomendação não está mais pendente ou foi decidida concorrentemente.");
        }

        log.info("Recommendation {} EDITED_AND_APPROVED by membership {}", recommendationId, membershipId);
        return findById(tenantId, recommendationId);
    }

    @Transactional
    public RecommendationItem reject(
        UUID tenantId,
        UUID recommendationId,
        String rejectionReason,
        UUID membershipId
    ) {
        RecommendationItem current = findById(tenantId, recommendationId);
        if (!"PENDING".equalsIgnoreCase(current.status())) {
            throw new IllegalStateException("Apenas recomendações PENDING podem ser rejeitadas. Status atual: " + current.status());
        }

        int rows = jdbcTemplate.update("""
            UPDATE public.trainer_ai_recommendations
               SET status = 'REJECTED',
                   rejection_reason = ?,
                   reviewed_by_membership_id = ?,
                   reviewed_at = now(),
                   updated_at = now()
             WHERE id = ? AND tenant_id = ? AND status = 'PENDING'
            """,
            rejectionReason != null ? rejectionReason.trim() : "Rejeitado pelo treinador",
            membershipId, recommendationId, tenantId
        );
        if (rows != 1) {
            throw new IllegalStateException("A recomendação não está mais pendente ou foi decidida concorrentemente.");
        }

        log.info("Recommendation {} REJECTED by membership {}", recommendationId, membershipId);
        return findById(tenantId, recommendationId);
    }

    @Transactional
    public RecommendationItem markApplied(UUID tenantId, UUID recommendationId) {
        RecommendationItem current = findById(tenantId, recommendationId);
        if (!"APPROVED".equalsIgnoreCase(current.status()) && !"EDITED_AND_APPROVED".equalsIgnoreCase(current.status())) {
            throw new IllegalStateException("Apenas recomendações aprovadas podem ser marcadas como aplicadas. Status: " + current.status());
        }

        int rows = jdbcTemplate.update("""
            UPDATE public.trainer_ai_recommendations
               SET status = 'APPLIED',
                   applied_at = now(),
                   updated_at = now()
             WHERE id = ?
               AND tenant_id = ?
               AND status IN ('APPROVED', 'EDITED_AND_APPROVED')
            """,
            recommendationId, tenantId
        );

        if (rows != 1) {
            throw new IllegalStateException(
                "A recomendação não está mais aprovada ou já foi aplicada concorrentemente."
            );
        }

        return findById(tenantId, recommendationId);
    }

    @Transactional(readOnly = true)
    public List<RecommendationItem> listRecommendations(UUID tenantId, String statusFilter) {
        String sql = """
            SELECT r.id, r.tenant_id, r.customer_id, c.full_name AS customer_name,
                   r.assessment_id, r.checkin_id, r.current_workout_summary,
                   r.problem_opportunity, r.evidence, r.suggestion, r.rationale,
                   r.expected_benefit, r.risks_limitations, r.confidence_level,
                   r.status, r.edited_suggestion, r.rejection_reason,
                   r.reviewed_by_membership_id, r.reviewed_at, r.applied_at, r.created_at
              FROM public.trainer_ai_recommendations r
              JOIN public.customers c ON c.tenant_id = r.tenant_id AND c.id = r.customer_id
             WHERE r.tenant_id = ?
            """ + (statusFilter != null && !statusFilter.isBlank() ? " AND r.status = ?" : "") +
            " ORDER BY r.created_at DESC LIMIT 100";

        if (statusFilter != null && !statusFilter.isBlank()) {
            return jdbcTemplate.query(sql, this::mapRow, tenantId, statusFilter.toUpperCase());
        } else {
            return jdbcTemplate.query(sql, this::mapRow, tenantId);
        }
    }

    @Transactional(readOnly = true)
    public RecommendationItem findById(UUID tenantId, UUID recommendationId) {
        List<RecommendationItem> items = jdbcTemplate.query("""
            SELECT r.id, r.tenant_id, r.customer_id, c.full_name AS customer_name,
                   r.assessment_id, r.checkin_id, r.current_workout_summary,
                   r.problem_opportunity, r.evidence, r.suggestion, r.rationale,
                   r.expected_benefit, r.risks_limitations, r.confidence_level,
                   r.status, r.edited_suggestion, r.rejection_reason,
                   r.reviewed_by_membership_id, r.reviewed_at, r.applied_at, r.created_at
              FROM public.trainer_ai_recommendations r
              JOIN public.customers c ON c.tenant_id = r.tenant_id AND c.id = r.customer_id
             WHERE r.tenant_id = ? AND r.id = ?
            """,
            this::mapRow,
            tenantId, recommendationId
        );

        if (items.isEmpty()) {
            throw new IllegalArgumentException("Recomendação não encontrada: " + recommendationId);
        }
        return items.get(0);
    }

    private RecommendationItem mapRow(java.sql.ResultSet rs, int rowNum) throws java.sql.SQLException {
        return new RecommendationItem(
            rs.getObject("id", UUID.class),
            rs.getObject("tenant_id", UUID.class),
            rs.getObject("customer_id", UUID.class),
            rs.getString("customer_name"),
            rs.getObject("assessment_id", UUID.class),
            rs.getObject("checkin_id", UUID.class),
            rs.getString("current_workout_summary"),
            rs.getString("problem_opportunity"),
            rs.getString("evidence"),
            rs.getString("suggestion"),
            rs.getString("rationale"),
            rs.getString("expected_benefit"),
            rs.getString("risks_limitations"),
            rs.getString("confidence_level"),
            rs.getString("status"),
            rs.getString("edited_suggestion"),
            rs.getString("rejection_reason"),
            rs.getObject("reviewed_by_membership_id", UUID.class),
            rs.getTimestamp("reviewed_at") != null ? rs.getTimestamp("reviewed_at").toInstant() : null,
            rs.getTimestamp("applied_at") != null ? rs.getTimestamp("applied_at").toInstant() : null,
            rs.getTimestamp("created_at").toInstant()
        );
    }
}
