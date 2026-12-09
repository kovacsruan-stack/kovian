package com.kovian.api.trainer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import com.kovian.api.tenant.TenantScoped;
import com.kovian.api.whatsapp.WhatsAppOutboxService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.CurrentSecurityContext;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Tenant-scoped controller for KOVIAN IA — Physical Evaluation & Evolution Intelligence.
 *
 * <p>Exposes assessment comparisons, student attention triage, report generation,
 * link token provisioning, and the mandatory human-in-the-loop recommendation workflow.
 */
@RestController
@RequestMapping("/api/tenants/{tenantSlug}/trainer/evolution")
@TenantScoped
public class TrainerEvolutionController {

    private final TenantAccessService tenantAccessService;
    private final JdbcTemplate jdbcTemplate;
    private final PhysicalEvolutionAnalyticsEngine analyticsEngine;
    private final KovianAiPhysicalEvolutionService aiEvolutionService;
    private final TrainerRecommendationService recommendationService;
    private final AssessmentTokenService tokenService;
    private final WhatsAppOutboxService whatsAppOutboxService;
    private final ObjectMapper objectMapper;

    public TrainerEvolutionController(
        TenantAccessService tenantAccessService,
        JdbcTemplate jdbcTemplate,
        PhysicalEvolutionAnalyticsEngine analyticsEngine,
        KovianAiPhysicalEvolutionService aiEvolutionService,
        TrainerRecommendationService recommendationService,
        AssessmentTokenService tokenService,
        @Autowired(required = false) WhatsAppOutboxService whatsAppOutboxService,
        ObjectMapper objectMapper
    ) {
        this.tenantAccessService = tenantAccessService;
        this.jdbcTemplate = jdbcTemplate;
        this.analyticsEngine = analyticsEngine;
        this.aiEvolutionService = aiEvolutionService;
        this.recommendationService = recommendationService;
        this.tokenService = tokenService;
        this.whatsAppOutboxService = whatsAppOutboxService;
        this.objectMapper = objectMapper;
    }

    public record EvolutionOverview(
        int totalStudentsTracked,
        int assessmentsUpToDate,
        int assessmentsPending,
        int studentsNeedingAttention,
        int recommendationsPending,
        int recommendationsApproved
    ) {}

    public record StudentAttentionCard(
        UUID customerId,
        String customerName,
        String phone,
        String mainObjective,
        String priority, // URGENT, HIGH, MEDIUM, NORMAL
        List<String> reasons,
        LocalDate lastAssessmentDate,
        LocalDate lastCheckinDate
    ) {}

    public record GenerateTokenRequest(
        @NotBlank String formType, // ANAMNESIS, CHECKIN, FULL_ASSESSMENT
        boolean sendViaWhatsApp,
        String customBaseUrl
    ) {}

    public record GenerateTokenResponse(
        UUID tokenId,
        UUID customerId,
        String publicUrl,
        String formType,
        Instant expiresAt,
        boolean queuedViaWhatsApp
    ) {}

    public record CreateAnamnesisRequest(
        @NotBlank String mainObjective,
        String priorExerciseHistory,
        String injuriesPainRestrictions,
        String healthConditions,
        String safetyMedications,
        String additionalNotes
    ) {}

    public record AnamnesisView(
        UUID id,
        UUID customerId,
        String mainObjective,
        String priorExerciseHistory,
        String injuriesPainRestrictions,
        String healthConditions,
        String safetyMedications,
        String additionalNotes,
        Instant completedAt
    ) {}

    public record EditAndApprovePayload(
        @NotBlank String editedSuggestion
    ) {}

    public record RejectPayload(
        String rejectionReason
    ) {}

    public record EvolutionReportView(
        UUID id,
        UUID customerId,
        String reportTitle,
        LocalDate periodStart,
        LocalDate periodEnd,
        String aiInterpretationText,
        String trainerObservations,
        Instant createdAt
    ) {}

    @GetMapping("/overview")
    public ResponseEntity<EvolutionOverview> getOverview(
        @PathVariable String tenantSlug,
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication
    ) {
        TenantMembership membership = tenantAccessService.resolveActiveMembership(authentication, tenantSlug);
        UUID tenantId = membership.tenantId();

        int totalStudents = queryCount("SELECT count(*) FROM public.customers WHERE tenant_id = ? AND status = 'ACTIVE'", tenantId);
        int pendingRecs = queryCount("SELECT count(*) FROM public.trainer_ai_recommendations WHERE tenant_id = ? AND status = 'PENDING'", tenantId);
        int approvedRecs = queryCount("SELECT count(*) FROM public.trainer_ai_recommendations WHERE tenant_id = ? AND status IN ('APPROVED', 'EDITED_AND_APPROVED', 'APPLIED')", tenantId);

        // Attention count: students with pain reported in last 30 days or no assessment > 45 days
        int attentionCount = queryCount("""
            SELECT count(DISTINCT c.id)
              FROM public.customers c
         LEFT JOIN public.trainer_wellness_checkins w ON w.tenant_id = c.tenant_id AND w.customer_id = c.id AND w.checked_at >= CURRENT_DATE - 30
         LEFT JOIN public.trainer_physical_assessments a ON a.tenant_id = c.tenant_id AND a.customer_id = c.id
             WHERE c.tenant_id = ? AND c.status = 'ACTIVE'
               AND (w.pain_reported = TRUE OR a.id IS NULL OR a.assessed_at < CURRENT_DATE - 45)
            """, tenantId);

        int assessmentsPending = queryCount("""
            SELECT count(DISTINCT c.id)
              FROM public.customers c
         LEFT JOIN public.trainer_physical_assessments a ON a.tenant_id = c.tenant_id AND a.customer_id = c.id
             WHERE c.tenant_id = ? AND c.status = 'ACTIVE'
               AND (a.id IS NULL OR a.assessed_at < CURRENT_DATE - 45)
            """, tenantId);

        int upToDate = Math.max(0, totalStudents - assessmentsPending);

        return ResponseEntity.ok(new EvolutionOverview(
            totalStudents, upToDate, assessmentsPending, attentionCount, pendingRecs, approvedRecs
        ));
    }

    @GetMapping("/attention-list")
    public ResponseEntity<List<StudentAttentionCard>> getAttentionList(
        @PathVariable String tenantSlug,
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication
    ) {
        TenantMembership membership = tenantAccessService.resolveActiveMembership(authentication, tenantSlug);
        UUID tenantId = membership.tenantId();

        List<StudentAttentionCard> list = jdbcTemplate.query("""
            SELECT c.id AS customer_id, c.full_name, c.phone,
                   an.main_objective,
                   MAX(a.assessed_at) AS last_assessment_date,
                   MAX(w.checked_at) AS last_checkin_date,
                   BOOL_OR(w.pain_reported) AS had_pain
              FROM public.customers c
         LEFT JOIN public.trainer_anamnesis an ON an.tenant_id = c.tenant_id AND an.customer_id = c.id
         LEFT JOIN public.trainer_physical_assessments a ON a.tenant_id = c.tenant_id AND a.customer_id = c.id
         LEFT JOIN public.trainer_wellness_checkins w ON w.tenant_id = c.tenant_id AND w.customer_id = c.id AND w.checked_at >= CURRENT_DATE - 30
             WHERE c.tenant_id = ? AND c.status = 'ACTIVE'
             GROUP BY c.id, c.full_name, c.phone, an.main_objective
             ORDER BY BOOL_OR(w.pain_reported) DESC, MAX(a.assessed_at) ASC NULLS FIRST
             LIMIT 50
            """,
            (rs, idx) -> {
                UUID custId = rs.getObject("customer_id", UUID.class);
                String name = rs.getString("full_name");
                String phone = rs.getString("phone");
                String obj = rs.getString("main_objective");
                Date lastAssDate = rs.getDate("last_assessment_date");
                Date lastChkDate = rs.getDate("last_checkin_date");
                boolean hadPain = rs.getBoolean("had_pain");

                List<String> reasons = new ArrayList<>();
                String priority = "NORMAL";

                if (hadPain) {
                    priority = "URGENT";
                    reasons.add("Relato de dor ou desconforto nos check-ins recentes.");
                }
                if (lastAssDate == null) {
                    if (!"URGENT".equals(priority)) priority = "HIGH";
                    reasons.add("Aluno sem nenhuma avaliação física inicial registrada.");
                } else if (lastAssDate.toLocalDate().isBefore(LocalDate.now().minusDays(45))) {
                    if (!"URGENT".equals(priority)) priority = "MEDIUM";
                    reasons.add("Avaliação completa vencida (> 45 dias).");
                }
                if (lastChkDate == null || lastChkDate.toLocalDate().isBefore(LocalDate.now().minusDays(15))) {
                    reasons.add("Check-in quinzenal pendente (> 15 dias).");
                }

                return new StudentAttentionCard(
                    custId, name, phone, obj != null ? obj : "A definir",
                    priority, reasons,
                    lastAssDate != null ? lastAssDate.toLocalDate() : null,
                    lastChkDate != null ? lastChkDate.toLocalDate() : null
                );
            },
            tenantId
        );

        return ResponseEntity.ok(list);
    }

    @GetMapping("/students/{customerId}/comparison")
    public ResponseEntity<PhysicalEvolutionAnalyticsEngine.EvolutionComparisonResult> getComparison(
        @PathVariable String tenantSlug,
        @PathVariable UUID customerId,
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication
    ) {
        TenantMembership membership = tenantAccessService.resolveActiveMembership(authentication, tenantSlug);
        UUID tenantId = membership.tenantId();

        // 1. Fetch latest 2 assessments
        List<PhysicalEvolutionAnalyticsEngine.AssessmentSnapshot> assessments = jdbcTemplate.query("""
            SELECT id, assessed_at, weight_kg, height_cm, bmi, waist_cm, abdomen_cm, hip_cm,
                   arm_right_cm, arm_left_cm, thigh_right_cm, thigh_left_cm, body_fat_pct, muscle_mass_kg
              FROM public.trainer_physical_assessments
             WHERE tenant_id = ? AND customer_id = ?
             ORDER BY assessed_at DESC, created_at DESC
             LIMIT 2
            """,
            (rs, idx) -> new PhysicalEvolutionAnalyticsEngine.AssessmentSnapshot(
                rs.getObject("id", UUID.class),
                rs.getDate("assessed_at").toLocalDate(),
                rs.getBigDecimal("weight_kg"),
                rs.getBigDecimal("height_cm"),
                rs.getBigDecimal("bmi"),
                rs.getBigDecimal("waist_cm"),
                rs.getBigDecimal("abdomen_cm"),
                rs.getBigDecimal("hip_cm"),
                rs.getBigDecimal("arm_right_cm"),
                rs.getBigDecimal("arm_left_cm"),
                rs.getBigDecimal("thigh_right_cm"),
                rs.getBigDecimal("thigh_left_cm"),
                rs.getBigDecimal("body_fat_pct"),
                rs.getBigDecimal("muscle_mass_kg")
            ),
            tenantId, customerId
        );

        // 2. Fetch recent checkins
        List<PhysicalEvolutionAnalyticsEngine.WellnessSnapshot> wellness = jdbcTemplate.query("""
            SELECT id, checked_at, energy_level, sleep_quality, training_adherence_pct,
                   nutrition_adherence_pct, soreness_level, pain_reported, pain_notes, general_notes
              FROM public.trainer_wellness_checkins
             WHERE tenant_id = ? AND customer_id = ?
             ORDER BY checked_at DESC
             LIMIT 6
            """,
            (rs, idx) -> new PhysicalEvolutionAnalyticsEngine.WellnessSnapshot(
                rs.getObject("id", UUID.class),
                rs.getDate("checked_at").toLocalDate(),
                rs.getInt("energy_level"),
                rs.getInt("sleep_quality"),
                rs.getInt("training_adherence_pct"),
                rs.getInt("nutrition_adherence_pct"),
                rs.getInt("soreness_level"),
                rs.getBoolean("pain_reported"),
                rs.getString("pain_notes"),
                rs.getString("general_notes")
            ),
            tenantId, customerId
        );

        // 3. Goal
        List<String> goals = jdbcTemplate.query("""
            SELECT main_objective FROM public.trainer_anamnesis WHERE tenant_id = ? AND customer_id = ? LIMIT 1
            """,
            (rs, idx) -> rs.getString("main_objective"),
            tenantId, customerId
        );
        String goal = !goals.isEmpty() ? goals.get(0) : "Condicionamento Geral";

        var current = !assessments.isEmpty() ? assessments.get(0) : null;
        var previous = assessments.size() > 1 ? assessments.get(1) : current;

        var result = analyticsEngine.compareAssessments(customerId, goal, current, previous, wellness);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/students/{customerId}/anamnesis")
    public ResponseEntity<AnamnesisView> getAnamnesis(
        @PathVariable String tenantSlug,
        @PathVariable UUID customerId,
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication
    ) {
        TenantMembership membership = tenantAccessService.resolveActiveMembership(authentication, tenantSlug);
        List<AnamnesisView> list = jdbcTemplate.query("""
            SELECT id, customer_id, main_objective, prior_exercise_history,
                   injuries_pain_restrictions, health_conditions, safety_medications,
                   additional_notes, completed_at
              FROM public.trainer_anamnesis
             WHERE tenant_id = ? AND customer_id = ?
            """,
            (rs, idx) -> new AnamnesisView(
                rs.getObject("id", UUID.class),
                rs.getObject("customer_id", UUID.class),
                rs.getString("main_objective"),
                rs.getString("prior_exercise_history"),
                rs.getString("injuries_pain_restrictions"),
                rs.getString("health_conditions"),
                rs.getString("safety_medications"),
                rs.getString("additional_notes"),
                rs.getTimestamp("completed_at").toInstant()
            ),
            membership.tenantId(), customerId
        );

        if (list.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(list.get(0));
    }

    @PostMapping("/students/{customerId}/anamnesis")
    public ResponseEntity<AnamnesisView> saveAnamnesis(
        @PathVariable String tenantSlug,
        @PathVariable UUID customerId,
        @Valid @RequestBody CreateAnamnesisRequest req,
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication
    ) {
        TenantMembership membership = tenantAccessService.resolveActiveMembership(authentication, tenantSlug);
        UUID id = UUID.randomUUID();

        jdbcTemplate.update("""
            INSERT INTO public.trainer_anamnesis (
                id, tenant_id, customer_id, main_objective, prior_exercise_history,
                injuries_pain_restrictions, health_conditions, safety_medications,
                additional_notes, completed_at, created_at, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, now(), now(), now())
            ON CONFLICT (tenant_id, customer_id) DO UPDATE SET
                main_objective = EXCLUDED.main_objective,
                prior_exercise_history = EXCLUDED.prior_exercise_history,
                injuries_pain_restrictions = EXCLUDED.injuries_pain_restrictions,
                health_conditions = EXCLUDED.health_conditions,
                safety_medications = EXCLUDED.safety_medications,
                additional_notes = EXCLUDED.additional_notes,
                completed_at = now(),
                updated_at = now()
            """,
            id, membership.tenantId(), customerId,
            req.mainObjective().trim(),
            req.priorExerciseHistory(),
            req.injuriesPainRestrictions(),
            req.healthConditions(),
            req.safetyMedications(),
            req.additionalNotes()
        );

        return getAnamnesis(tenantSlug, customerId, authentication);
    }

    @PostMapping("/students/{customerId}/generate-token")
    public ResponseEntity<GenerateTokenResponse> generateToken(
        @PathVariable String tenantSlug,
        @PathVariable UUID customerId,
        @Valid @RequestBody GenerateTokenRequest req,
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication
    ) {
        TenantMembership membership = tenantAccessService.resolveActiveMembership(authentication, tenantSlug);
        var tokenResult = tokenService.issueToken(membership.tenantId(), customerId, req.formType(), Duration.ofDays(7));

        String baseUrl = (req.customBaseUrl() != null && !req.customBaseUrl().isBlank())
            ? req.customBaseUrl().replaceAll("/+$", "")
            : "https://kovian.app";
        String publicUrl = baseUrl + "/avaliacao/" + tokenResult.rawToken();

        boolean queuedWa = false;
        if (req.sendViaWhatsApp() && whatsAppOutboxService != null) {
            List<String> phones = jdbcTemplate.query(
                "SELECT phone FROM public.customers WHERE tenant_id = ? AND id = ?",
                (rs, idx) -> rs.getString("phone"),
                membership.tenantId(), customerId
            );
            if (!phones.isEmpty() && phones.get(0) != null && !phones.get(0).isBlank()) {
                String msg = String.format(
                    "Olá! Seu formulário de acompanhamento do Studio RK está disponível para preenchimento no link: %s (link seguro de uso único).",
                    publicUrl
                );
                whatsAppOutboxService.enqueueMessage(
                    membership.tenantId(), phones.get(0), msg, "ASSESSMENT_LINK", "token-" + tokenResult.tokenId()
                );
                queuedWa = true;
            }
        }

        return ResponseEntity.ok(new GenerateTokenResponse(
            tokenResult.tokenId(), customerId, publicUrl, tokenResult.formType(), tokenResult.expiresAt(), queuedWa
        ));
    }

    @PostMapping("/students/{customerId}/ai-recommendation")
    public ResponseEntity<TrainerRecommendationService.RecommendationItem> triggerAiRecommendation(
        @PathVariable String tenantSlug,
        @PathVariable UUID customerId,
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication
    ) {
        TenantMembership membership = tenantAccessService.resolveActiveMembership(authentication, tenantSlug);
        var comparisonResp = getComparison(tenantSlug, customerId, authentication);
        var comparison = comparisonResp.getBody();

        List<String> goals = jdbcTemplate.query(
            "SELECT main_objective FROM public.trainer_anamnesis WHERE tenant_id = ? AND customer_id = ? LIMIT 1",
            (rs, idx) -> rs.getString("main_objective"),
            membership.tenantId(), customerId
        );
        String goal = !goals.isEmpty() ? goals.get(0) : "Condicionamento Geral";

        var draft = aiEvolutionService.generateRecommendation("Treino Periodizado Studio RK", goal, comparison);
        var item = recommendationService.createPendingRecommendation(
            membership.tenantId(), customerId, null, null, draft
        );
        return ResponseEntity.ok(item);
    }

    @GetMapping("/recommendations")
    public ResponseEntity<List<TrainerRecommendationService.RecommendationItem>> listRecommendations(
        @PathVariable String tenantSlug,
        @RequestParam(required = false) String status,
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication
    ) {
        TenantMembership membership = tenantAccessService.resolveActiveMembership(authentication, tenantSlug);
        return ResponseEntity.ok(recommendationService.listRecommendations(membership.tenantId(), status));
    }

    @PostMapping("/recommendations/{id}/approve")
    public ResponseEntity<TrainerRecommendationService.RecommendationItem> approveRecommendation(
        @PathVariable String tenantSlug,
        @PathVariable UUID id,
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication
    ) {
        TenantMembership membership = tenantAccessService.resolveActiveMembership(authentication, tenantSlug);
        var updated = recommendationService.approve(membership.tenantId(), id, membership.membershipId());
        return ResponseEntity.ok(updated);
    }

    @PostMapping("/recommendations/{id}/edit-and-approve")
    public ResponseEntity<TrainerRecommendationService.RecommendationItem> editAndApprove(
        @PathVariable String tenantSlug,
        @PathVariable UUID id,
        @Valid @RequestBody EditAndApprovePayload payload,
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication
    ) {
        TenantMembership membership = tenantAccessService.resolveActiveMembership(authentication, tenantSlug);
        var updated = recommendationService.editAndApprove(
            membership.tenantId(), id, payload.editedSuggestion(), membership.membershipId()
        );
        return ResponseEntity.ok(updated);
    }

    @PostMapping("/recommendations/{id}/reject")
    public ResponseEntity<TrainerRecommendationService.RecommendationItem> rejectRecommendation(
        @PathVariable String tenantSlug,
        @PathVariable UUID id,
        @Valid @RequestBody RejectPayload payload,
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication
    ) {
        TenantMembership membership = tenantAccessService.resolveActiveMembership(authentication, tenantSlug);
        var updated = recommendationService.reject(
            membership.tenantId(), id, payload.rejectionReason(), membership.membershipId()
        );
        return ResponseEntity.ok(updated);
    }

    @GetMapping("/students/{customerId}/reports/generate")
    public ResponseEntity<EvolutionReportView> generateReport(
        @PathVariable String tenantSlug,
        @PathVariable UUID customerId,
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication
    ) {
        TenantMembership membership = tenantAccessService.resolveActiveMembership(authentication, tenantSlug);
        var comparison = getComparison(tenantSlug, customerId, authentication).getBody();

        List<String> goals = jdbcTemplate.query(
            "SELECT main_objective FROM public.trainer_anamnesis WHERE tenant_id = ? AND customer_id = ? LIMIT 1",
            (rs, idx) -> rs.getString("main_objective"),
            membership.tenantId(), customerId
        );
        String goal = !goals.isEmpty() ? goals.get(0) : "Condicionamento Geral";

        var insight = aiEvolutionService.generateEvolutionAnalysis(goal, comparison);
        UUID reportId = UUID.randomUUID();
        LocalDate start = comparison != null ? comparison.previousPeriodDate() : LocalDate.now().minusDays(30);
        LocalDate end = comparison != null ? comparison.currentPeriodDate() : LocalDate.now();

        jdbcTemplate.update("""
            INSERT INTO public.trainer_evolution_reports (
                id, tenant_id, customer_id, report_title, period_start, period_end,
                ai_interpretation_text, trainer_observations, generated_by_membership_id, created_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, now())
            """,
            reportId, membership.tenantId(), customerId,
            "Relatório de Evolução Física · Studio RK",
            Date.valueOf(start), Date.valueOf(end),
            insight.summaryText() + " | Tendência: " + insight.trendClassification(),
            "Relatório gerado automaticamente para acompanhamento técnico periódico do treinador.",
            membership.membershipId()
        );

        return ResponseEntity.ok(new EvolutionReportView(
            reportId, customerId, "Relatório de Evolução Física · Studio RK",
            start, end, insight.summaryText(), "Relatório gerado automaticamente para acompanhamento técnico periódico.",
            Instant.now()
        ));
    }

    private int queryCount(String sql, Object... params) {
        Integer val = jdbcTemplate.queryForObject(sql, Integer.class, params);
        return val != null ? val : 0;
    }
}
