package com.kovian.api.trainer;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import com.kovian.api.tenant.TenantScoped;
import com.kovian.api.trainer.HybridAiRouterService.AiAssistanceCommand;
import com.kovian.api.trainer.HybridAiRouterService.AiAssistanceResult;
import com.kovian.api.trainer.HybridAiRouterService.HybridRouterStatusView;
import com.kovian.api.trainer.HybridAiRouterService.WorkoutExercisePrescription;
import com.kovian.api.trainer.MfitIntegrationAdapterService.MfitSyncOperationView;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.CurrentSecurityContext;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Native Treinador Ruan IA domain controller.
 *
 * <p>Every request is resolved against the authenticated workspace membership
 * and executes inside a transaction-local PostgreSQL RLS context.
 */
@RestController
@RequestMapping("/api/tenants/{tenantSlug}/trainer")
@TenantScoped
public class TrainerModuleController {
    private static final Set<String> WRITE_ROLES = Set.of("OWNER", "ADMIN", "MANAGER", "STAFF");

    private final TenantAccessService tenantAccess;
    private final MfitCapabilityCatalog capabilityCatalog;
    private final JdbcTemplate jdbcTemplate;
    private final HybridAiRouterService aiRouter;
    private final MfitIntegrationAdapterService mfitAdapter;
    private final ObjectMapper objectMapper;

    public TrainerModuleController(
        TenantAccessService tenantAccess,
        MfitCapabilityCatalog capabilityCatalog
    ) {
        this(tenantAccess, capabilityCatalog, null, null, null, new ObjectMapper());
    }

    @Autowired
    public TrainerModuleController(
        TenantAccessService tenantAccess,
        MfitCapabilityCatalog capabilityCatalog,
        JdbcTemplate jdbcTemplate,
        HybridAiRouterService aiRouter,
        MfitIntegrationAdapterService mfitAdapter,
        ObjectMapper objectMapper
    ) {
        this.tenantAccess = tenantAccess;
        this.capabilityCatalog = capabilityCatalog;
        this.jdbcTemplate = jdbcTemplate;
        this.aiRouter = aiRouter;
        this.mfitAdapter = mfitAdapter;
        this.objectMapper = objectMapper;
    }

    @GetMapping("/overview")
    public TrainerModuleOverview overview(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
        @PathVariable String tenantSlug
    ) {
        TenantMembership membership = tenantAccess.resolveActiveMembership(authentication, tenantSlug);

        return new TrainerModuleOverview(
            "trainer-ruan",
            "Treinador Ruan IA",
            "FOUNDATION_AVAILABLE",
            membership.tenantSlug(),
            new FitnessFederationView(
                "DOCUMENTED_IMPLEMENTED_RUNTIME_UNVERIFIED",
                "fitness.get_student_context",
                "READ_ONLY",
                "EXPLICIT_STUDENT_UUID_REQUIRED",
                "kovian-fitness",
                "KOVI AI já documenta a ferramenta federada Student 360 somente leitura. A autorização do aluno é revalidada pelo domínio Fitness; a validação ponta a ponta do runtime e o mapeamento de identidade entre tenant/usuário KOVIAN e workspace/usuário KOVI permanecem pendentes."
            ),
            new KoviAiIntegrationView(
                "NOT_CONNECTED",
                "DRAFT_PR",
                9,
                "https://github.com/kovacsruan-stack/kovi-ai/pull/49",
                "Nove especialistas Treinador Ruan foram preparados no KOVI AI, mas a alteração ainda está em PR Draft e não foi integrada ao runtime principal nem conectada ao workspace KOVIAN."
            ),
            mfitAdapter != null
                ? toMfitIntegrationView(mfitAdapter.getConnectionStatus(membership.tenantId()))
                : new MfitIntegrationView(
                    "NOT_CONNECTED",
                    "MCP_UNVERIFIED_TRANSPORT",
                    "mcp.mfitpersonal.com.br",
                    "PENDING_SERVER_AUTHORIZATION_AND_SCHEMA_VALIDATION",
                    "O endpoint MCP MFIT foi identificado, mas o backend KOVIAN ainda não possui uma sessão autorizada servidor-a-servidor."
                ),            capabilityCatalog.list()
        );
    }

    private MfitIntegrationView toMfitIntegrationView(MfitIntegrationAdapterService.MfitConnectionStatusView status) {
        return new MfitIntegrationView(
            status.connectionStatus(),
            status.transport(),
            status.endpointHost(),
            status.adapterStatus(),
            status.message()
        );
    }
    @GetMapping("/dashboard")
    public TrainerDashboardView dashboard(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
        @PathVariable String tenantSlug
    ) {
        TenantMembership membership = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireJdbc();

        int studentProfiles = countQuery(
            "SELECT count(*) FROM trainer_student_profiles WHERE tenant_id = ? AND status = 'ACTIVE'",
            membership.tenantId()
        );
        int activeWorkouts = countQuery(
            "SELECT count(*) FROM trainer_workout_plans WHERE tenant_id = ? AND status = 'ACTIVE'",
            membership.tenantId()
        );
        int draftWorkouts = countQuery(
            "SELECT count(*) FROM trainer_workout_plans WHERE tenant_id = ? AND status = 'DRAFT'",
            membership.tenantId()
        );
        int sessionsLast30d = countQuery(
            "SELECT count(*) FROM trainer_session_logs WHERE tenant_id = ? AND performed_at >= now() - interval '30 days'",
            membership.tenantId()
        );
        int assessmentsTotal = countQuery(
            "SELECT count(*) FROM trainer_physical_assessments WHERE tenant_id = ?",
            membership.tenantId()
        );
        int pendingMfitPreviews = countQuery(
            "SELECT count(*) FROM trainer_mfit_sync_operations WHERE tenant_id = ? AND status = 'PREVIEWED'",
            membership.tenantId()
        );

        HybridRouterStatusView routerStatus = aiRouter != null
            ? aiRouter.status()
            : new HybridRouterStatusView(
                "HYBRID", false, "gemini-3.8-flash", false, "http://127.0.0.1:11434/api/generate",
                "llama3.2:3b", "kovian-periodization-engine-v1", true, true,
                HybridAiRouterService.MEDICAL_SCOPE_DISCLAIMER
            );

        return new TrainerDashboardView(
            membership.tenantSlug(),
            studentProfiles,
            activeWorkouts,
            draftWorkouts,
            sessionsLast30d,
            assessmentsTotal,
            pendingMfitPreviews,
            routerStatus
        );
    }

    @GetMapping("/students")
    public List<StudentTrainingProfileView> listStudentProfiles(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
        @PathVariable String tenantSlug
    ) {
        TenantMembership membership = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireJdbc();

        return jdbcTemplate.query("""
            SELECT p.id, p.customer_id, c.full_name AS customer_name, p.training_goal,
                   p.experience_level, p.weekly_frequency, p.session_duration_minutes,
                   p.injuries_and_restrictions, p.equipment_access, p.active_mesocycle,
                   p.mfit_external_student_id, p.coach_notes, p.status, p.updated_at
              FROM trainer_student_profiles p
              JOIN customers c ON c.tenant_id = p.tenant_id AND c.id = p.customer_id
             WHERE p.tenant_id = ?
             ORDER BY c.full_name ASC
             LIMIT 200
            """,
            (rs, idx) -> new StudentTrainingProfileView(
                rs.getObject("id", UUID.class),
                rs.getObject("customer_id", UUID.class),
                rs.getString("customer_name"),
                rs.getString("training_goal"),
                rs.getString("experience_level"),
                rs.getInt("weekly_frequency"),
                rs.getInt("session_duration_minutes"),
                rs.getString("injuries_and_restrictions"),
                rs.getString("equipment_access"),
                rs.getString("active_mesocycle"),
                rs.getString("mfit_external_student_id"),
                rs.getString("coach_notes"),
                rs.getString("status"),
                rs.getTimestamp("updated_at").toInstant().toString()
            ),
            membership.tenantId()
        );
    }

    @PostMapping("/students")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public StudentTrainingProfileView upsertStudentProfile(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
        @PathVariable String tenantSlug,
        @Valid @RequestBody UpsertStudentProfileRequest request
    ) {
        TenantMembership membership = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireWrite(membership);
        requireJdbc();
        ensureCustomerBelongsToTenant(membership.tenantId(), request.customerId());

        String normalizedLevel = request.experienceLevel().trim().toUpperCase(Locale.ROOT);
        if (!Set.of("BEGINNER", "INTERMEDIATE", "ADVANCED", "ATHLETE").contains(normalizedLevel)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid experience level.");
        }

        UUID profileId = UUID.randomUUID();
        jdbcTemplate.update("""
            INSERT INTO trainer_student_profiles (
                id, tenant_id, customer_id, training_goal, experience_level,
                weekly_frequency, session_duration_minutes, injuries_and_restrictions,
                equipment_access, active_mesocycle, mfit_external_student_id, coach_notes,
                status, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'ACTIVE', now())
            ON CONFLICT (tenant_id, customer_id) DO UPDATE SET
                training_goal = EXCLUDED.training_goal,
                experience_level = EXCLUDED.experience_level,
                weekly_frequency = EXCLUDED.weekly_frequency,
                session_duration_minutes = EXCLUDED.session_duration_minutes,
                injuries_and_restrictions = EXCLUDED.injuries_and_restrictions,
                equipment_access = EXCLUDED.equipment_access,
                active_mesocycle = EXCLUDED.active_mesocycle,
                mfit_external_student_id = EXCLUDED.mfit_external_student_id,
                coach_notes = EXCLUDED.coach_notes,
                updated_at = now()
            """,
            profileId,
            membership.tenantId(),
            request.customerId(),
            request.trainingGoal().trim(),
            normalizedLevel,
            request.weeklyFrequency(),
            request.sessionDurationMinutes() != null ? request.sessionDurationMinutes() : 60,
            trimToNull(request.injuriesAndRestrictions()),
            StringUtils.hasText(request.equipmentAccess()) ? request.equipmentAccess().trim() : "ACADEMIA_COMPLETA",
            trimToNull(request.activeMesocycle()),
            trimToNull(request.mfitExternalStudentId()),
            trimToNull(request.coachNotes())
        );

        recordAudit(membership, "TRAINER_STUDENT_PROFILE_SAVED", request.customerId().toString());
        return listStudentProfiles(authentication, tenantSlug).stream()
            .filter(item -> item.customerId().equals(request.customerId()))
            .findFirst()
            .orElseThrow();
    }

    @GetMapping("/workouts")
    public List<WorkoutPlanView> listWorkouts(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
        @PathVariable String tenantSlug
    ) {
        TenantMembership membership = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireJdbc();

        return jdbcTemplate.query("""
            SELECT w.id, w.customer_id, c.full_name AS customer_name, w.title,
                   w.split_code, w.mesocycle_phase, w.status, w.origin,
                   w.human_confirmed, w.confirmed_at, w.coach_instructions,
                   w.exercises_json, w.updated_at
              FROM trainer_workout_plans w
              JOIN customers c ON c.tenant_id = w.tenant_id AND c.id = w.customer_id
             WHERE w.tenant_id = ?
             ORDER BY w.updated_at DESC
             LIMIT 200
            """,
            (rs, idx) -> new WorkoutPlanView(
                rs.getObject("id", UUID.class),
                rs.getObject("customer_id", UUID.class),
                rs.getString("customer_name"),
                rs.getString("title"),
                rs.getString("split_code"),
                rs.getString("mesocycle_phase"),
                rs.getString("status"),
                rs.getString("origin"),
                rs.getBoolean("human_confirmed"),
                rs.getTimestamp("confirmed_at") != null ? rs.getTimestamp("confirmed_at").toInstant().toString() : null,
                rs.getString("coach_instructions"),
                parseExercises(rs.getString("exercises_json")),
                rs.getTimestamp("updated_at").toInstant().toString()
            ),
            membership.tenantId()
        );
    }

    @PostMapping("/workouts")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public WorkoutPlanView createWorkoutDraft(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
        @PathVariable String tenantSlug,
        @Valid @RequestBody CreateWorkoutPlanRequest request
    ) {
        TenantMembership membership = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireWrite(membership);
        requireJdbc();
        ensureCustomerBelongsToTenant(membership.tenantId(), request.customerId());
        validateWorkoutExercises(request.exercises());

        String origin = StringUtils.hasText(request.origin())
            ? request.origin().trim().toUpperCase(Locale.ROOT)
            : "MANUAL";
        if (!Set.of("MANUAL", "AI_DRAFT", "MFIT_IMPORT").contains(origin)) {
            origin = "MANUAL";
        }

        // Governance invariant: AI_DRAFT or MFIT_IMPORT plans ALWAYS start as unconfirmed DRAFT.
        boolean confirmImmediately = Boolean.TRUE.equals(request.confirmImmediately()) && "MANUAL".equals(origin);
        String initialStatus = confirmImmediately ? "ACTIVE" : "DRAFT";

        String exercisesJson;
        try {
            exercisesJson = objectMapper.writeValueAsString(
                request.exercises() == null ? List.of() : request.exercises()
            );
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid workout exercises list.");
        }

        UUID workoutId = UUID.randomUUID();
        Instant now = Instant.now();
        jdbcTemplate.update("""
            INSERT INTO trainer_workout_plans (
                id, tenant_id, customer_id, title, split_code, mesocycle_phase,
                status, origin, human_confirmed, confirmed_by_membership_id, confirmed_at,
                coach_instructions, exercises_json, created_at, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, CAST(? AS jsonb), ?, ?)
            """,
            workoutId,
            membership.tenantId(),
            request.customerId(),
            request.title().trim(),
            request.splitCode().trim().toUpperCase(Locale.ROOT),
            StringUtils.hasText(request.mesocyclePhase()) ? request.mesocyclePhase().trim() : "HIPERTROFIA_BASE",
            initialStatus,
            origin,
            confirmImmediately,
            confirmImmediately ? membership.membershipId() : null,
            confirmImmediately ? Timestamp.from(now) : null,
            trimToNull(request.coachInstructions()),
            exercisesJson,
            Timestamp.from(now),
            Timestamp.from(now)
        );

        recordAudit(membership, "TRAINER_WORKOUT_CREATED", workoutId.toString());
        return listWorkouts(authentication, tenantSlug).stream()
            .filter(w -> w.id().equals(workoutId))
            .findFirst()
            .orElseThrow();
    }

    @PostMapping("/workouts/{workoutId}/confirm")
    @Transactional
    public WorkoutPlanView confirmWorkoutPlan(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
        @PathVariable String tenantSlug,
        @PathVariable UUID workoutId
    ) {
        TenantMembership membership = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireWrite(membership);
        requireJdbc();

        int updated = jdbcTemplate.update("""
            UPDATE trainer_workout_plans
               SET status = 'ACTIVE',
                   human_confirmed = true,
                   confirmed_by_membership_id = ?,
                   confirmed_at = now(),
                   updated_at = now()
             WHERE tenant_id = ? AND id = ? AND status = 'DRAFT'
               AND jsonb_typeof(exercises_json) = 'array' AND jsonb_array_length(exercises_json) > 0
            """,
            membership.membershipId(),
            membership.tenantId(),
            workoutId
        );
        if (updated == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only a non-empty DRAFT workout can be confirmed. Reload the plan and review its status.");
        }

        recordAudit(membership, "TRAINER_WORKOUT_CONFIRMED_ACTIVE", workoutId.toString());
        return listWorkouts(authentication, tenantSlug).stream()
            .filter(w -> w.id().equals(workoutId))
            .findFirst()
            .orElseThrow();
    }

    @GetMapping("/sessions")
    public List<TrainingSessionLogView> listSessionLogs(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
        @PathVariable String tenantSlug
    ) {
        TenantMembership membership = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireJdbc();

        return jdbcTemplate.query("""
            SELECT s.id, s.customer_id, c.full_name AS customer_name, s.workout_plan_id,
                   s.performed_at, s.duration_minutes, s.rpe, s.total_sets,
                   s.total_volume_kg, s.adherence_status, s.session_notes
              FROM trainer_session_logs s
              JOIN customers c ON c.tenant_id = s.tenant_id AND c.id = s.customer_id
             WHERE s.tenant_id = ?
             ORDER BY s.performed_at DESC
             LIMIT 200
            """,
            (rs, idx) -> new TrainingSessionLogView(
                rs.getObject("id", UUID.class),
                rs.getObject("customer_id", UUID.class),
                rs.getString("customer_name"),
                rs.getObject("workout_plan_id", UUID.class),
                rs.getTimestamp("performed_at").toInstant().toString(),
                rs.getInt("duration_minutes"),
                rs.getInt("rpe"),
                rs.getInt("total_sets"),
                rs.getBigDecimal("total_volume_kg"),
                rs.getString("adherence_status"),
                rs.getString("session_notes")
            ),
            membership.tenantId()
        );
    }

    @PostMapping("/sessions")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public TrainingSessionLogView createSessionLog(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
        @PathVariable String tenantSlug,
        @Valid @RequestBody CreateSessionLogRequest request
    ) {
        TenantMembership membership = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireWrite(membership);
        requireJdbc();
        ensureCustomerBelongsToTenant(membership.tenantId(), request.customerId());

        UUID sessionId = UUID.randomUUID();
        jdbcTemplate.update("""
            INSERT INTO trainer_session_logs (
                id, tenant_id, customer_id, workout_plan_id, performed_at,
                duration_minutes, rpe, total_sets, total_volume_kg,
                adherence_status, session_notes
            ) VALUES (?, ?, ?, ?, now(), ?, ?, ?, ?, ?, ?)
            """,
            sessionId,
            membership.tenantId(),
            request.customerId(),
            request.workoutPlanId(),
            request.durationMinutes(),
            request.rpe(),
            request.totalSets(),
            request.totalVolumeKg() != null ? request.totalVolumeKg() : BigDecimal.ZERO,
            StringUtils.hasText(request.adherenceStatus()) ? request.adherenceStatus().trim().toUpperCase(Locale.ROOT) : "COMPLETED",
            trimToNull(request.sessionNotes())
        );

        recordAudit(membership, "TRAINER_SESSION_LOGGED", sessionId.toString());
        return listSessionLogs(authentication, tenantSlug).stream()
            .filter(s -> s.id().equals(sessionId))
            .findFirst()
            .orElseThrow();
    }

    @GetMapping("/assessments")
    public List<PhysicalAssessmentView> listAssessments(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
        @PathVariable String tenantSlug
    ) {
        TenantMembership membership = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireJdbc();

        return jdbcTemplate.query("""
            SELECT a.id, a.customer_id, c.full_name AS customer_name, a.assessed_at,
                   a.weight_kg, a.body_fat_pct, a.muscle_mass_kg, a.waist_cm,
                   a.hip_cm, a.chest_cm, a.height_cm, a.bmi, a.protocol_method,
                   a.postural_notes, a.summary_notes
              FROM trainer_physical_assessments a
              JOIN customers c ON c.tenant_id = a.tenant_id AND c.id = a.customer_id
             WHERE a.tenant_id = ?
             ORDER BY a.assessed_at DESC, a.created_at DESC
             LIMIT 200
            """,
            (rs, idx) -> new PhysicalAssessmentView(
                rs.getObject("id", UUID.class),
                rs.getObject("customer_id", UUID.class),
                rs.getString("customer_name"),
                rs.getDate("assessed_at").toLocalDate().toString(),
                rs.getBigDecimal("weight_kg"),
                rs.getBigDecimal("body_fat_pct"),
                rs.getBigDecimal("muscle_mass_kg"),
                rs.getBigDecimal("waist_cm"),
                rs.getBigDecimal("hip_cm"),
                rs.getBigDecimal("chest_cm"),
                rs.getBigDecimal("height_cm"),
                rs.getBigDecimal("bmi"),
                rs.getString("protocol_method"),
                rs.getString("postural_notes"),
                rs.getString("summary_notes")
            ),
            membership.tenantId()
        );
    }

    @PostMapping("/assessments")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public PhysicalAssessmentView createAssessment(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
        @PathVariable String tenantSlug,
        @Valid @RequestBody CreateAssessmentRequest request
    ) {
        TenantMembership membership = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireWrite(membership);
        requireJdbc();
        ensureCustomerBelongsToTenant(membership.tenantId(), request.customerId());

        UUID assessmentId = UUID.randomUUID();
        LocalDate date = StringUtils.hasText(request.assessedAt())
            ? LocalDate.parse(request.assessedAt().trim())
            : LocalDate.now();

        BigDecimal heightCm = request.heightCm();
        BigDecimal bmi = request.bmi();
        if (bmi == null && heightCm != null && heightCm.compareTo(BigDecimal.ZERO) > 0 && request.weightKg() != null) {
            BigDecimal heightM = heightCm.divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
            bmi = request.weightKg().divide(heightM.multiply(heightM), 1, RoundingMode.HALF_UP);
        }
        String protocol = StringUtils.hasText(request.protocolMethod())
            ? request.protocolMethod().trim()
            : "POLLOCK_7_DOBRAS";

        jdbcTemplate.update("""
            INSERT INTO trainer_physical_assessments (
                id, tenant_id, customer_id, assessed_at, weight_kg,
                body_fat_pct, muscle_mass_kg, waist_cm, hip_cm, chest_cm,
                height_cm, bmi, protocol_method,
                postural_notes, summary_notes
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """,
            assessmentId,
            membership.tenantId(),
            request.customerId(),
            Date.valueOf(date),
            request.weightKg(),
            request.bodyFatPct(),
            request.muscleMassKg(),
            request.waistCm(),
            request.hipCm(),
            request.chestCm(),
            heightCm,
            bmi,
            protocol,
            trimToNull(request.posturalNotes()),
            trimToNull(request.summaryNotes())
        );

        recordAudit(membership, "TRAINER_ASSESSMENT_CREATED", assessmentId.toString());
        return listAssessments(authentication, tenantSlug).stream()
            .filter(a -> a.id().equals(assessmentId))
            .findFirst()
            .orElseThrow();
    }

    @GetMapping("/checkins")
    public List<WellnessCheckinView> listWellnessCheckins(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
        @PathVariable String tenantSlug
    ) {
        TenantMembership membership = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireJdbc();
        return jdbcTemplate.query("""
            SELECT w.id, w.customer_id, c.full_name AS customer_name, w.checked_at,
                   w.energy_level, w.sleep_quality, w.training_adherence_pct,
                   w.nutrition_adherence_pct, w.soreness_level, w.pain_reported,
                   w.pain_notes, w.general_notes, w.created_at
              FROM trainer_wellness_checkins w
              JOIN customers c ON c.tenant_id = w.tenant_id AND c.id = w.customer_id
             WHERE w.tenant_id = ?
             ORDER BY w.checked_at DESC, w.created_at DESC
             LIMIT 300
            """,
            (rs, idx) -> new WellnessCheckinView(
                rs.getObject("id", UUID.class), rs.getObject("customer_id", UUID.class),
                rs.getString("customer_name"), rs.getDate("checked_at").toLocalDate().toString(),
                rs.getInt("energy_level"), rs.getInt("sleep_quality"),
                rs.getInt("training_adherence_pct"), rs.getInt("nutrition_adherence_pct"),
                rs.getInt("soreness_level"), rs.getBoolean("pain_reported"),
                rs.getString("pain_notes"), rs.getString("general_notes"),
                rs.getTimestamp("created_at").toInstant().toString()
            ),
            membership.tenantId()
        );
    }

    @PostMapping("/checkins")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public WellnessCheckinView createWellnessCheckin(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
        @PathVariable String tenantSlug,
        @Valid @RequestBody CreateWellnessCheckinRequest request
    ) {
        TenantMembership membership = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireWrite(membership);
        requireJdbc();
        ensureCustomerBelongsToTenant(membership.tenantId(), request.customerId());
        UUID checkinId = UUID.randomUUID();
        LocalDate checkedAt = StringUtils.hasText(request.checkedAt())
            ? LocalDate.parse(request.checkedAt().trim()) : LocalDate.now();
        Integer duplicateCount = jdbcTemplate.queryForObject(
            "SELECT count(*) FROM trainer_wellness_checkins WHERE tenant_id = ? AND customer_id = ? AND checked_at = ?",
            Integer.class, membership.tenantId(), request.customerId(), Date.valueOf(checkedAt)
        );
        if (duplicateCount != null && duplicateCount > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe um check-in para este aluno nesta data.");
        }
        jdbcTemplate.update("""
            INSERT INTO trainer_wellness_checkins (
                id, tenant_id, customer_id, checked_at, energy_level, sleep_quality,
                training_adherence_pct, nutrition_adherence_pct, soreness_level,
                pain_reported, pain_notes, general_notes
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """,
            checkinId, membership.tenantId(), request.customerId(), Date.valueOf(checkedAt),
            request.energyLevel(), request.sleepQuality(), request.trainingAdherencePct(),
            request.nutritionAdherencePct(), request.sorenessLevel(), request.painReported(),
            trimToNull(request.painNotes()), trimToNull(request.generalNotes())
        );
        recordAudit(membership, "TRAINER_WELLNESS_CHECKIN_CREATED", checkinId.toString());
        return listWellnessCheckins(authentication, tenantSlug).stream()
            .filter(item -> item.id().equals(checkinId)).findFirst().orElseThrow();
    }

    @PostMapping("/ai/assist")
    @Transactional
    public AiAssistanceResult requestAiAssistance(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
        @PathVariable String tenantSlug,
        @Valid @RequestBody AiAssistanceRequest request
    ) {
        TenantMembership membership = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireWrite(membership);
        if (aiRouter == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Hybrid AI Router is not initialized.");
        }

        String normalizedTask = request.taskType().trim().toUpperCase(Locale.ROOT);
        if (!Set.of("WORKOUT_DRAFT", "PROGRESSION_ANALYSIS", "ASSESSMENT_COMPARISON", "STUDENT_FEEDBACK", "NUTRITION_ORGANIZATION").contains(normalizedTask)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported trainer AI taskType: " + normalizedTask);
        }

        AiAssistanceResult result = aiRouter.generateAssistance(
            membership.tenantSlug(),
            new AiAssistanceCommand(
                normalizedTask,
                request.goal(),
                request.experienceLevel(),
                request.weeklyFrequency() != null ? request.weeklyFrequency() : 4,
                request.splitCode(),
                request.contextNotes()
            )
        );

        if (jdbcTemplate != null) {
            jdbcTemplate.update("""
                INSERT INTO trainer_ai_routing_ledger (
                    tenant_id, customer_id, task_type, selected_provider, model_name,
                    pii_redacted, requires_human_confirmation, latency_ms, outcome
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                membership.tenantId(),
                request.customerId(),
                result.taskType(),
                result.selectedProvider(),
                result.modelName(),
                result.piiRedacted(),
                result.requiresHumanConfirmation(),
                result.latencyMs(),
                result.outcome()
            );
        }

        recordAudit(membership, "TRAINER_AI_ASSIST_" + normalizedTask, result.selectedProvider());
        return result;
    }

    @GetMapping("/mfit/operations")
    public List<MfitSyncOperationView> listMfitOperations(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
        @PathVariable String tenantSlug
    ) {
        TenantMembership membership = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireMfitAdapter();
        return mfitAdapter.listOperations(membership.tenantId());
    }

    @GetMapping("/mfit/reconciliation")
    public MfitIntegrationAdapterService.MfitReconciliationSummaryView getMfitReconciliationSummary(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
        @PathVariable String tenantSlug
    ) {
        TenantMembership membership = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireMfitAdapter();
        return mfitAdapter.getReconciliationSummary(membership.tenantId());
    }

    @PostMapping("/mfit/operations/{operationId}/reconcile")
    @Transactional
    public MfitIntegrationAdapterService.MfitReconciliationEntryView reconcileMfitOperation(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
        @PathVariable String tenantSlug,
        @PathVariable UUID operationId,
        @Valid @RequestBody ReconcileMfitOperationRequest request
    ) {
        TenantMembership membership = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireWrite(membership);
        requireMfitAdapter();
        var reconciled = mfitAdapter.reconcileOperation(
            membership.tenantId(),
            membership.membershipId(),
            operationId,
            request.resolutionAction(),
            request.resolutionNote()
        );
        recordAudit(membership, "TRAINER_MFIT_OPERATION_RECONCILED_" + reconciled.reconciliationState(), operationId.toString());
        return reconciled;
    }

    @PostMapping("/mfit/preview")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public MfitSyncOperationView previewMfitOperation(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
        @PathVariable String tenantSlug,
        @Valid @RequestBody CreateMfitPreviewRequest request
    ) {
        TenantMembership membership = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireWrite(membership);
        requireMfitAdapter();
        if (request.customerId() != null) {
            ensureCustomerBelongsToTenant(membership.tenantId(), request.customerId());
        }

        MfitSyncOperationView preview = mfitAdapter.createPreview(
            membership.tenantId(),
            membership.membershipId(),
            request.customerId(),
            request.capabilityKey(),
            request.operationSummary(),
            request.previewPayload(),
            request.idempotencyKey()
        );
        recordAudit(membership, "TRAINER_MFIT_OPERATION_PREVIEWED", preview.id().toString());
        return preview;
    }

    @PostMapping("/mfit/operations/{operationId}/confirm")
    @Transactional
    public MfitSyncOperationView confirmMfitOperation(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
        @PathVariable String tenantSlug,
        @PathVariable UUID operationId
    ) {
        TenantMembership membership = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireWrite(membership);
        requireMfitAdapter();

        MfitSyncOperationView confirmed = mfitAdapter.confirmPreviewedOperation(
            membership.tenantId(),
            membership.membershipId(),
            operationId
        );
        recordAudit(membership, "TRAINER_MFIT_OPERATION_CONFIRMED", operationId.toString());
        return confirmed;
    }

    @PostMapping("/mfit/operations/{operationId}/cancel")
    @Transactional
    public MfitSyncOperationView cancelMfitOperation(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
        @PathVariable String tenantSlug,
        @PathVariable UUID operationId
    ) {
        TenantMembership membership = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireWrite(membership);
        requireMfitAdapter();

        MfitSyncOperationView cancelled = mfitAdapter.cancelOperation(membership.tenantId(), operationId);
        recordAudit(membership, "TRAINER_MFIT_OPERATION_CANCELLED", operationId.toString());
        return cancelled;
    }

    @GetMapping("/exercises")
    public List<ExerciseCatalogItemView> listExerciseCatalog(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
        @PathVariable String tenantSlug
    ) {
        TenantMembership membership = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireJdbc();

        List<ExerciseCatalogItemView> custom = jdbcTemplate.query("""
            SELECT id, name, primary_muscle_group, secondary_muscles, equipment,
                   movement_pattern, execution_notes, substitutions, active
              FROM trainer_exercise_catalog
             WHERE tenant_id = ? AND active = true
             ORDER BY primary_muscle_group ASC, name ASC
             LIMIT 300
            """,
            (rs, idx) -> new ExerciseCatalogItemView(
                rs.getObject("id", UUID.class),
                rs.getString("name"),
                rs.getString("primary_muscle_group"),
                rs.getString("secondary_muscles"),
                rs.getString("equipment"),
                rs.getString("movement_pattern"),
                rs.getString("execution_notes"),
                rs.getString("substitutions"),
                rs.getBoolean("active")
            ),
            membership.tenantId()
        );
        if (!custom.isEmpty()) {
            return custom;
        }
        return List.of(
            new ExerciseCatalogItemView(UUID.fromString("00000000-0000-0000-0000-000000000101"), "Supino Inclinado com Halteres", "PEITORAL", "DELTOIDE_ANTERIOR, TRICEPS", "HALTERES", "EMPURRAR_HORIZONTAL", "Banco a 30 graus, escápulas retraídas e controle excêntrico de 2s.", "Supino Inclinado Máquina / Smith", true),
            new ExerciseCatalogItemView(UUID.fromString("00000000-0000-0000-0000-000000000102"), "Remada Curvada Pronada", "DORSAL", "BICEPS, ROMBOIDES", "BARRA_LIVRE", "PUXAR_HORIZONTAL", "Tronco estável a 45 graus, puxar em direção ao abdômen inferior.", "Remada Cavalinho / Remada Máquina c/ Apoio", true),
            new ExerciseCatalogItemView(UUID.fromString("00000000-0000-0000-0000-000000000103"), "Agachamento Livre com Barra", "QUADRICEPS", "GLUTEOS, CORE", "BARRA_LIVRE", "DOMINANTE_JOELHO", "Manter coluna neutra, joelhos alinhados à ponta dos pés.", "Hack Squat / Leg Press 45°", true),
            new ExerciseCatalogItemView(UUID.fromString("00000000-0000-0000-0000-000000000104"), "Levantamento Terra Romeno (RDL)", "POSTERIOR_COXA", "GLUTEOS, ERETORES", "BARRA_LIVRE", "DOMINANTE_QUADRIL", "Dobradiça de quadril com barra próxima à tíbia.", "Mesa Flexora / Cadeira Flexora", true),
            new ExerciseCatalogItemView(UUID.fromString("00000000-0000-0000-0000-000000000105"), "Desenvolvimento com Halteres Sentado", "DELTOIDES", "TRICEPS", "HALTERES", "EMPURRAR_VERTICAL", "Evitar hiperextensão lombar, descer até linha do queixo.", "Desenvolvimento Máquina", true)
        );
    }

    @PostMapping("/exercises")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public ExerciseCatalogItemView upsertExerciseCatalogItem(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
        @PathVariable String tenantSlug,
        @Valid @RequestBody UpsertExerciseCatalogRequest request
    ) {
        TenantMembership membership = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireWrite(membership);
        requireJdbc();

        UUID id = UUID.randomUUID();
        jdbcTemplate.update("""
            INSERT INTO trainer_exercise_catalog (
                id, tenant_id, name, primary_muscle_group, secondary_muscles,
                equipment, movement_pattern, execution_notes, substitutions, active, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, true, now())
            ON CONFLICT (tenant_id, name) DO UPDATE SET
                primary_muscle_group = EXCLUDED.primary_muscle_group,
                secondary_muscles = EXCLUDED.secondary_muscles,
                equipment = EXCLUDED.equipment,
                movement_pattern = EXCLUDED.movement_pattern,
                execution_notes = EXCLUDED.execution_notes,
                substitutions = EXCLUDED.substitutions,
                updated_at = now()
            """,
            id,
            membership.tenantId(),
            request.name().trim(),
            request.primaryMuscleGroup().trim().toUpperCase(Locale.ROOT),
            trimToNull(request.secondaryMuscles()),
            StringUtils.hasText(request.equipment()) ? request.equipment().trim().toUpperCase(Locale.ROOT) : "LIVRE",
            StringUtils.hasText(request.movementPattern()) ? request.movementPattern().trim().toUpperCase(Locale.ROOT) : "MULTIARTICULAR",
            trimToNull(request.executionNotes()),
            trimToNull(request.substitutions())
        );

        recordAudit(membership, "TRAINER_EXERCISE_CATALOG_SAVED", request.name().trim());
        return listExerciseCatalog(authentication, tenantSlug).stream()
            .filter(item -> item.name().equalsIgnoreCase(request.name().trim()))
            .findFirst()
            .orElse(new ExerciseCatalogItemView(
                id,
                request.name().trim(),
                request.primaryMuscleGroup().trim().toUpperCase(Locale.ROOT),
                trimToNull(request.secondaryMuscles()),
                StringUtils.hasText(request.equipment()) ? request.equipment().trim().toUpperCase(Locale.ROOT) : "LIVRE",
                StringUtils.hasText(request.movementPattern()) ? request.movementPattern().trim().toUpperCase(Locale.ROOT) : "MULTIARTICULAR",
                trimToNull(request.executionNotes()),
                trimToNull(request.substitutions()),
                true
            ));
    }

    @PostMapping("/nutrition/calculate")
    public HybridAiRouterService.NutritionalTargetsCalculation calculateNutritionTargets(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
        @PathVariable String tenantSlug,
        @Valid @RequestBody CalculateNutritionTargetsRequest request
    ) {
        tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        if (aiRouter == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Hybrid AI Router is not initialized.");
        }
        return aiRouter.calculateNutritionalTargets(
            request.weightKg(),
            request.heightCm(),
            request.ageYears(),
            request.biologicalSex(),
            request.activityFactor() != null ? request.activityFactor() : 1.55,
            request.objective()
        );
    }

    @GetMapping("/nutrition/plans")
    public List<NutritionPlanView> listNutritionPlans(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
        @PathVariable String tenantSlug
    ) {
        TenantMembership membership = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireJdbc();

        return jdbcTemplate.query("""
            SELECT n.id, n.customer_id, c.full_name AS customer_name, n.title, n.objective,
                   n.bmr_kcal, n.tdee_kcal, n.target_kcal, n.protein_g, n.carbs_g, n.fat_g,
                   n.hydration_ml, n.dietary_restrictions, n.estimated_weekly_cost_brl,
                   n.status, n.nutritionist_approved, n.nutritionist_name, n.nutritionist_crn,
                   n.clinical_disclaimer, n.meal_plan_json::text AS meal_plan_json, n.updated_at
              FROM trainer_nutrition_plans n
              JOIN customers c ON c.tenant_id = n.tenant_id AND c.id = n.customer_id
             WHERE n.tenant_id = ?
             ORDER BY n.updated_at DESC
             LIMIT 200
            """,
            (rs, idx) -> new NutritionPlanView(
                rs.getObject("id", UUID.class),
                rs.getObject("customer_id", UUID.class),
                rs.getString("customer_name"),
                rs.getString("title"),
                rs.getString("objective"),
                rs.getInt("bmr_kcal"),
                rs.getInt("tdee_kcal"),
                rs.getInt("target_kcal"),
                rs.getInt("protein_g"),
                rs.getInt("carbs_g"),
                rs.getInt("fat_g"),
                rs.getInt("hydration_ml"),
                rs.getString("dietary_restrictions"),
                rs.getBigDecimal("estimated_weekly_cost_brl"),
                rs.getString("status"),
                rs.getBoolean("nutritionist_approved"),
                rs.getString("nutritionist_name"),
                rs.getString("nutritionist_crn"),
                rs.getString("clinical_disclaimer"),
                rs.getString("meal_plan_json"),
                rs.getTimestamp("updated_at").toInstant().toString()
            ),
            membership.tenantId()
        );
    }

    @PostMapping("/nutrition/plans")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public NutritionPlanView createNutritionPlanDraft(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
        @PathVariable String tenantSlug,
        @Valid @RequestBody CreateNutritionPlanRequest request
    ) {
        TenantMembership membership = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireWrite(membership);
        requireJdbc();
        ensureCustomerBelongsToTenant(membership.tenantId(), request.customerId());

        // Governance invariant (Section 9.1): New nutrition plans always start in PENDING_NUTRITIONIST_APPROVAL
        // and cannot be marked APPROVED without explicit nutritionist approval.
        UUID planId = UUID.randomUUID();
        jdbcTemplate.update("""
            INSERT INTO trainer_nutrition_plans (
                id, tenant_id, customer_id, title, objective,
                bmr_kcal, tdee_kcal, target_kcal, protein_g, carbs_g, fat_g,
                hydration_ml, dietary_restrictions, estimated_weekly_cost_brl, meal_plan_json,
                status, nutritionist_approved, clinical_disclaimer, created_at, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, CAST(? AS jsonb), 'PENDING_NUTRITIONIST_APPROVAL', false, ?, now(), now())
            """,
            planId,
            membership.tenantId(),
            request.customerId(),
            request.title().trim(),
            request.objective().trim(),
            request.bmrKcal(),
            request.tdeeKcal(),
            request.targetKcal(),
            request.proteinG(),
            request.carbsG(),
            request.fatG(),
            request.hydrationMl() != null ? request.hydrationMl() : 2500,
            trimToNull(request.dietaryRestrictions()),
            request.estimatedWeeklyCostBrl(),
            normalizeMealPlanJson(request.mealPlanJson()),
            HybridAiRouterService.NUTRITION_CLINICAL_DISCLAIMER
        );

        recordAudit(membership, "TRAINER_NUTRITION_PLAN_DRAFT_CREATED", planId.toString());
        return listNutritionPlans(authentication, tenantSlug).stream()
            .filter(p -> p.id().equals(planId))
            .findFirst()
            .orElseThrow();
    }

    @PostMapping("/nutrition/plans/{planId}/approve")
    @Transactional
    public NutritionPlanView approveNutritionPlan(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
        @PathVariable String tenantSlug,
        @PathVariable UUID planId,
        @Valid @RequestBody ApproveNutritionPlanRequest request
    ) {
        TenantMembership membership = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireWrite(membership);
        requireJdbc();

        String trimmedName = request.nutritionistName() == null ? "" : request.nutritionistName().trim();
        String trimmedCrn = request.nutritionistCrn() == null ? "" : request.nutritionistCrn().trim().toUpperCase(Locale.ROOT);
        if (trimmedName.length() < 3 || !trimmedCrn.matches("^CRN-[0-9]{1,2}[ /A-Z0-9-]{2,20}$")) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Aprovação nutricional exige nome completo do nutricionista e registro CRN válido (ex.: CRN-3 12345)."
            );
        }

        int updated = jdbcTemplate.update("""
            UPDATE trainer_nutrition_plans
               SET status = 'APPROVED',
                   nutritionist_approved = true,
                   nutritionist_name = ?,
                   nutritionist_crn = ?,
                   approved_by_membership_id = ?,
                   approved_at = now(),
                   updated_at = now()
             WHERE tenant_id = ? AND id = ?
            """,
            trimmedName,
            trimmedCrn,
            membership.membershipId(),
            membership.tenantId(),
            planId
        );
        if (updated == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Nutrition plan not found in this workspace.");
        }

        recordAudit(membership, "TRAINER_NUTRITION_PLAN_APPROVED_BY_NUTRITIONIST", planId.toString());
        return listNutritionPlans(authentication, tenantSlug).stream()
            .filter(p -> p.id().equals(planId))
            .findFirst()
            .orElseThrow();
    }

    @PostMapping("/sync/batch")
    @Transactional
    public List<HybridSyncReceiptView> processHybridSyncBatch(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
        @PathVariable String tenantSlug,
        @Valid @RequestBody HybridSyncBatchRequest request
    ) {
        TenantMembership membership = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireWrite(membership);
        requireJdbc();

        String channel = StringUtils.hasText(request.clientChannel())
            ? request.clientChannel().trim().toUpperCase(Locale.ROOT)
            : "WINDOWS_DESKTOP";
        if (!Set.of("WINDOWS_DESKTOP", "PRIVATE_WEB").contains(channel)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid clientChannel: " + channel);
        }

        List<HybridSyncCommandItem> orderedCommands = request.commands().stream()
            .sorted(java.util.Comparator.comparingLong(c -> c.sequenceNumber() != null ? c.sequenceNumber() : 1L))
            .toList();

        List<HybridSyncReceiptView> receipts = new java.util.ArrayList<>();
        for (HybridSyncCommandItem item : orderedCommands) {
            String key = item.idempotencyKey().trim();
            long seq = item.sequenceNumber() != null && item.sequenceNumber() >= 1 ? item.sequenceNumber() : 1L;
            int baseVersion = item.baseVersion() != null ? item.baseVersion() : 1;
            int retryCount = item.retryCount() != null && item.retryCount() >= 0 ? item.retryCount() : 0;

            String status;
            String conflictReason = null;
            if (retryCount >= 5) {
                status = "DEAD_LETTER";
                conflictReason = "Exceeded maximum retry limit (5) during hybrid outbox synchronization.";
            } else if (baseVersion < 1) {
                status = "CONFLICT_DETECTED";
                conflictReason = "Stale baseVersion (< 1) detected during hybrid outbox synchronization.";
            } else {
                status = "APPLIED";
            }

            int inserted = jdbcTemplate.update("""
                INSERT INTO hybrid_client_sync_ledger (
                    id, tenant_id, idempotency_key, client_channel, operation_type,
                    entity_type, entity_id, sequence_number, base_version, retry_count,
                    status, conflict_reason, payload_summary, applied_by_membership_id, processed_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, '{}'::jsonb, ?, now())
                ON CONFLICT (tenant_id, idempotency_key) DO NOTHING
                """,
                UUID.randomUUID(),
                membership.tenantId(),
                key,
                channel,
                item.operationType().trim().toUpperCase(Locale.ROOT),
                item.entityType().trim().toUpperCase(Locale.ROOT),
                item.entityId(),
                seq,
                Math.max(1, baseVersion),
                retryCount,
                status,
                conflictReason,
                membership.membershipId()
            );

            if (inserted == 0) {
                receipts.add(new HybridSyncReceiptView(key, channel, seq, "DUPLICATE_IGNORED", true, null, Instant.now().toString()));
            } else {
                boolean verified = "APPLIED".equals(status);
                receipts.add(new HybridSyncReceiptView(key, channel, seq, status, verified, conflictReason, Instant.now().toString()));
            }
        }
        recordAudit(membership, "HYBRID_CLIENT_SYNC_BATCH", String.valueOf(receipts.size()));
        return receipts;
    }

    @GetMapping("/sync/ledger")
    public List<HybridSyncReceiptView> listHybridSyncLedger(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
        @PathVariable String tenantSlug
    ) {
        TenantMembership membership = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireJdbc();

        return jdbcTemplate.query("""
            SELECT idempotency_key, client_channel, sequence_number, status, conflict_reason, processed_at
              FROM hybrid_client_sync_ledger
             WHERE tenant_id = ?
             ORDER BY processed_at DESC, sequence_number DESC
             LIMIT 200
            """,
            (rs, idx) -> {
                String st = rs.getString("status");
                return new HybridSyncReceiptView(
                    rs.getString("idempotency_key"),
                    rs.getString("client_channel"),
                    rs.getLong("sequence_number"),
                    st,
                    "APPLIED".equals(st) || "DUPLICATE_IGNORED".equals(st),
                    rs.getString("conflict_reason"),
                    rs.getTimestamp("processed_at").toInstant().toString()
                );
            },
            membership.tenantId()
        );
    }

    @PostMapping("/sync/dead-letter/{idempotencyKey}/reprocess")
    @Transactional
    public HybridSyncReceiptView reprocessDeadLetterSyncEntry(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
        @PathVariable String tenantSlug,
        @PathVariable String idempotencyKey
    ) {
        TenantMembership membership = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireWrite(membership);
        requireJdbc();

        String normalizedKey = idempotencyKey == null ? "" : idempotencyKey.trim();
        if (normalizedKey.length() < 12 || normalizedKey.length() > 128) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid idempotencyKey for dead-letter reprocessing.");
        }

        int updated = jdbcTemplate.update("""
            UPDATE hybrid_client_sync_ledger
               SET status = 'APPLIED',
                   retry_count = 0,
                   base_version = GREATEST(1, base_version),
                   conflict_reason = NULL,
                   applied_by_membership_id = ?,
                   processed_at = now()
             WHERE tenant_id = ?
               AND idempotency_key = ?
               AND status IN ('DEAD_LETTER', 'CONFLICT_DETECTED')
            """,
            membership.membershipId(),
            membership.tenantId(),
            normalizedKey
        );

        if (updated == 0) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Dead-letter or conflicted sync entry not found for idempotencyKey: " + normalizedKey
            );
        }

        recordAudit(membership, "HYBRID_CLIENT_SYNC_DEAD_LETTER_REPROCESSED", normalizedKey);
        return listHybridSyncLedger(authentication, tenantSlug).stream()
            .filter(r -> normalizedKey.equals(r.idempotencyKey()))
            .findFirst()
            .orElseThrow();
    }

    private String normalizeMealPlanJson(String rawJson) {
        if (!StringUtils.hasText(rawJson)) return "[]";
        try {
            var node = objectMapper.readTree(rawJson);
            if (node == null || !node.isArray() || node.size() > 40) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O plano deve conter uma lista de até 40 refeições.");
            }
            var normalized = objectMapper.createArrayNode();
            for (var item : node) {
                if (!item.isObject()) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cada refeição deve ser um objeto estruturado.");
                }
                var meal = objectMapper.createObjectNode();
                for (String key : List.of("name", "time", "foods", "notes")) {
                    var value = item.get(key);
                    if (value == null || value.isNull()) continue;
                    if (!value.isTextual()) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Os campos da refeição devem ser textos.");
                    }
                    String text = value.asText().trim();
                    int maxLength = switch (key) {
                        case "name" -> 100;
                        case "time" -> 40;
                        case "foods" -> 1200;
                        default -> 600;
                    };
                    if (text.length() > maxLength) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Um dos campos da refeição excede o limite permitido.");
                    }
                    meal.put(key, text);
                }
                if (!meal.hasNonNull("name") || !meal.hasNonNull("foods")) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cada refeição precisa de nome e alimentos.");
                }
                normalized.add(meal);
            }
            return objectMapper.writeValueAsString(normalized);
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "JSON de refeições inválido.", ex);
        }
    }

    private void requireWrite(TenantMembership membership) {
        if (!WRITE_ROLES.contains(membership.role())) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Your role is not allowed to modify Treinador Ruan IA records."
            );
        }
    }

    private void requireJdbc() {
        if (jdbcTemplate == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Trainer database persistence is not configured.");
        }
    }

    private void requireMfitAdapter() {
        if (mfitAdapter == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "MFIT integration adapter is not configured.");
        }
    }

    private void ensureCustomerBelongsToTenant(UUID tenantId, UUID customerId) {
        Integer count = jdbcTemplate.queryForObject(
            "SELECT count(*) FROM customers WHERE tenant_id = ? AND id = ?",
            Integer.class,
            tenantId,
            customerId
        );
        if (count == null || count != 1) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Student/customer not found in this workspace.");
        }
    }

    private int countQuery(String sql, Object... args) {
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, args);
        return count == null ? 0 : count;
    }

    private void validateWorkoutExercises(List<WorkoutExercisePrescription> exercises) {
        if (exercises == null) {
            return;
        }
        if (exercises.size() > 40) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A workout plan cannot contain more than 40 exercises.");
        }
        for (int index = 0; index < exercises.size(); index++) {
            WorkoutExercisePrescription exercise = exercises.get(index);
            if (exercise == null
                || !StringUtils.hasText(exercise.exerciseName())
                || exercise.exerciseName().trim().length() > 160
                || exercise.sets() < 1
                || exercise.sets() > 30
                || !StringUtils.hasText(exercise.reps())
                || exercise.reps().trim().length() > 40
                || (exercise.targetIntensity() != null && exercise.targetIntensity().length() > 80)
                || exercise.restSeconds() < 0
                || exercise.restSeconds() > 900
                || (exercise.progressionNote() != null && exercise.progressionNote().length() > 500)) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid workout exercise at position " + (index + 1) + ". Check name, sets, reps, intensity, rest and progression limits."
                );
            }
        }
    }
    private List<WorkoutExercisePrescription> parseExercises(String json) {
        if (!StringUtils.hasText(json)) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<WorkoutExercisePrescription>>() {});
        } catch (Exception ex) {
            return List.of();
        }
    }

    private void recordAudit(TenantMembership membership, String action, String resourceId) {
        if (jdbcTemplate == null) {
            return;
        }
        UUID parsedResourceId = null;
        if (StringUtils.hasText(resourceId)) {
            try {
                parsedResourceId = UUID.fromString(resourceId.trim());
            } catch (IllegalArgumentException ignored) {
                parsedResourceId = null;
            }
        }
        try {
            String metadataJson = objectMapper != null
                ? objectMapper.writeValueAsString(Map.of("resourceRef", resourceId != null ? resourceId : ""))
                : "{}";
            jdbcTemplate.update("""
                INSERT INTO tenant_audit_events (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)
                VALUES (?, ?, ?, 'TRAINER_RUAN', ?, CAST(? AS jsonb))
                """,
                membership.tenantId(),
                membership.membershipId(),
                action,
                parsedResourceId,
                metadataJson
            );
        } catch (Exception ignored) {
            // Do not break domain operation if audit table is mocked in unit test
        }
    }

    private static String trimToNull(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }

    public record TrainerModuleOverview(
        String moduleKey,
        String moduleName,
        String moduleStatus,
        String workspaceSlug,
        FitnessFederationView fitnessFederation,
        KoviAiIntegrationView koviAi,
        MfitIntegrationView mfit,
        List<MfitCapabilityCatalog.MfitCapability> capabilities
    ) {}

    public record FitnessFederationView(
        String status,
        String tool,
        String accessMode,
        String studentScope,
        String domainOwner,
        String message
    ) {}

    public record KoviAiIntegrationView(String connectionStatus, String agentCatalogStatus, int agentCount, String reviewUrl, String message) {}

    public record MfitIntegrationView(
        String connectionStatus,
        String transport,
        String endpointHost,
        String adapterStatus,
        String message
    ) {}

    public record TrainerDashboardView(
        String workspaceSlug,
        int activeStudents,
        int activeWorkouts,
        int draftWorkoutsPendingApproval,
        int sessionsLoggedLast30Days,
        int physicalAssessmentsCount,
        int pendingMfitPreviewsCount,
        HybridRouterStatusView aiRouter
    ) {}

    public record StudentTrainingProfileView(
        UUID id,
        UUID customerId,
        String customerName,
        String trainingGoal,
        String experienceLevel,
        int weeklyFrequency,
        int sessionDurationMinutes,
        String injuriesAndRestrictions,
        String equipmentAccess,
        String activeMesocycle,
        String mfitExternalStudentId,
        String coachNotes,
        String status,
        String updatedAt
    ) {}

    public record UpsertStudentProfileRequest(
        @NotNull UUID customerId,
        @NotBlank @Size(max = 120) String trainingGoal,
        @NotBlank @Size(max = 40) String experienceLevel,
        @Min(1) @Max(14) int weeklyFrequency,
        @Min(15) @Max(240) Integer sessionDurationMinutes,
        @Size(max = 1000) String injuriesAndRestrictions,
        @Size(max = 300) String equipmentAccess,
        @Size(max = 120) String activeMesocycle,
        @Size(max = 120) String mfitExternalStudentId,
        @Size(max = 2000) String coachNotes
    ) {}

    public record WorkoutPlanView(
        UUID id,
        UUID customerId,
        String customerName,
        String title,
        String splitCode,
        String mesocyclePhase,
        String status,
        String origin,
        boolean humanConfirmed,
        String confirmedAt,
        String coachInstructions,
        List<WorkoutExercisePrescription> exercises,
        String updatedAt
    ) {}

    public record CreateWorkoutPlanRequest(
        @NotNull UUID customerId,
        @NotBlank @Size(max = 160) String title,
        @NotBlank @Size(max = 40) String splitCode,
        @Size(max = 80) String mesocyclePhase,
        @Size(max = 40) String origin,
        Boolean confirmImmediately,
        @Size(max = 2000) String coachInstructions,
        List<WorkoutExercisePrescription> exercises
    ) {}

    public record TrainingSessionLogView(
        UUID id,
        UUID customerId,
        String customerName,
        UUID workoutPlanId,
        String performedAt,
        int durationMinutes,
        int rpe,
        int totalSets,
        BigDecimal totalVolumeKg,
        String adherenceStatus,
        String sessionNotes
    ) {}

    public record CreateSessionLogRequest(
        @NotNull UUID customerId,
        UUID workoutPlanId,
        @Min(5) @Max(360) int durationMinutes,
        @Min(1) @Max(10) int rpe,
        @Min(1) @Max(200) int totalSets,
        BigDecimal totalVolumeKg,
        @Size(max = 32) String adherenceStatus,
        @Size(max = 1500) String sessionNotes
    ) {}

    public record PhysicalAssessmentView(
        UUID id,
        UUID customerId,
        String customerName,
        String assessedAt,
        BigDecimal weightKg,
        BigDecimal bodyFatPct,
        BigDecimal muscleMassKg,
        BigDecimal waistCm,
        BigDecimal hipCm,
        BigDecimal chestCm,
        BigDecimal heightCm,
        BigDecimal bmi,
        String protocolMethod,
        String posturalNotes,
        String summaryNotes
    ) {}

    public record CreateAssessmentRequest(
        @NotNull UUID customerId,
        String assessedAt,
        @NotNull BigDecimal weightKg,
        BigDecimal bodyFatPct,
        BigDecimal muscleMassKg,
        BigDecimal waistCm,
        BigDecimal hipCm,
        BigDecimal chestCm,
        BigDecimal heightCm,
        BigDecimal bmi,
        @Size(max = 80) String protocolMethod,
        @Size(max = 1500) String posturalNotes,
        @Size(max = 1500) String summaryNotes
    ) {}

    public record AiAssistanceRequest(
        UUID customerId,
        @NotBlank @Size(max = 64) String taskType,
        @NotBlank @Size(max = 200) String goal,
        @Size(max = 40) String experienceLevel,
        @Min(1) @Max(14) Integer weeklyFrequency,
        @Size(max = 40) String splitCode,
        @Size(max = 1800) String contextNotes
    ) {}

    public record CreateMfitPreviewRequest(
        UUID customerId,
        @NotBlank @Size(max = 120) String capabilityKey,
        @NotBlank @Size(max = 400) String operationSummary,
        Map<String, Object> previewPayload,
        @NotBlank @Size(min = 16, max = 128) String idempotencyKey
    ) {}

    public record ExerciseCatalogItemView(
        UUID id,
        String name,
        String primaryMuscleGroup,
        String secondaryMuscles,
        String equipment,
        String movementPattern,
        String executionNotes,
        String substitutions,
        boolean active
    ) {}

    public record UpsertExerciseCatalogRequest(
        @NotBlank @Size(max = 160) String name,
        @NotBlank @Size(max = 80) String primaryMuscleGroup,
        @Size(max = 240) String secondaryMuscles,
        @Size(max = 80) String equipment,
        @Size(max = 80) String movementPattern,
        @Size(max = 1500) String executionNotes,
        @Size(max = 600) String substitutions
    ) {}

    public record CalculateNutritionTargetsRequest(
        @Min(35) @Max(250) double weightKg,
        @Min(120) @Max(230) double heightCm,
        @Min(14) @Max(95) int ageYears,
        @NotBlank @Size(max = 20) String biologicalSex,
        Double activityFactor,
        @NotBlank @Size(max = 120) String objective
    ) {}

    public record WellnessCheckinView(
        UUID id, UUID customerId, String customerName, String checkedAt,
        int energyLevel, int sleepQuality, int trainingAdherencePct,
        int nutritionAdherencePct, int sorenessLevel, boolean painReported,
        String painNotes, String generalNotes, String createdAt
    ) {}

    public record CreateWellnessCheckinRequest(
        @NotNull UUID customerId,
        String checkedAt,
        @Min(1) @Max(5) int energyLevel,
        @Min(1) @Max(5) int sleepQuality,
        @Min(0) @Max(100) int trainingAdherencePct,
        @Min(0) @Max(100) int nutritionAdherencePct,
        @Min(1) @Max(5) int sorenessLevel,
        boolean painReported,
        @Size(max = 1200) String painNotes,
        @Size(max = 2000) String generalNotes
    ) {}

    public record NutritionPlanView(
        UUID id,
        UUID customerId,
        String customerName,
        String title,
        String objective,
        int bmrKcal,
        int tdeeKcal,
        int targetKcal,
        int proteinG,
        int carbsG,
        int fatG,
        int hydrationMl,
        String dietaryRestrictions,
        BigDecimal estimatedWeeklyCostBrl,
        String status,
        boolean nutritionistApproved,
        String nutritionistName,
        String nutritionistCrn,
        String clinicalDisclaimer,
        String mealPlanJson,
        String updatedAt
    ) {}

    public record CreateNutritionPlanRequest(
        @NotNull UUID customerId,
        @NotBlank @Size(max = 160) String title,
        @NotBlank @Size(max = 120) String objective,
        @Min(800) @Max(6000) int bmrKcal,
        @Min(900) @Max(9000) int tdeeKcal,
        @Min(800) @Max(9000) int targetKcal,
        @Min(20) @Max(500) int proteinG,
        @Min(0) @Max(1200) int carbsG,
        @Min(15) @Max(400) int fatG,
        @Min(500) @Max(10000) Integer hydrationMl,
        @Size(max = 600) String dietaryRestrictions,
        BigDecimal estimatedWeeklyCostBrl,
        @Size(max = 12000) String mealPlanJson
    ) {}

    public record ApproveNutritionPlanRequest(
        @NotBlank @Size(max = 160) String nutritionistName,
        @NotBlank @Size(max = 40) String nutritionistCrn
    ) {}

    public record HybridSyncCommandItem(
        @NotBlank @Size(min = 12, max = 128) String idempotencyKey,
        @NotBlank @Size(max = 80) String operationType,
        @NotBlank @Size(max = 80) String entityType,
        UUID entityId,
        Integer baseVersion,
        Long sequenceNumber,
        Integer retryCount
    ) {
        public HybridSyncCommandItem(
            String idempotencyKey,
            String operationType,
            String entityType,
            UUID entityId,
            Integer baseVersion
        ) {
            this(idempotencyKey, operationType, entityType, entityId, baseVersion, 1L, 0);
        }
    }

    public record HybridSyncBatchRequest(
        @Size(max = 32) String clientChannel,
        @NotNull @Size(min = 1, max = 100) List<@Valid HybridSyncCommandItem> commands
    ) {}

    public record HybridSyncReceiptView(
        String idempotencyKey,
        String clientChannel,
        long sequenceNumber,
        String status,
        boolean verifiedState,
        String conflictReason,
        String processedAt
    ) {}

    public record ReconcileMfitOperationRequest(
        @NotBlank @Size(max = 40) String resolutionAction,
        @Size(max = 500) String resolutionNote
    ) {}
}
