package com.kovian.api.trainer;

import com.kovian.api.customer.CustomerPortalRateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Duration;
import java.sql.Date;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public controller for student assessment forms without requiring a portal or login.
 *
 * <p>Secured by cryptographic single-use tokens sent via WhatsApp links.
 * Enforces anti-replay, server-side validation and no-store caching headers.
 */
@RestController
@RequestMapping("/api/public/assessment-forms")
public class PublicAssessmentController {
    private static final Logger log = LoggerFactory.getLogger(PublicAssessmentController.class);

    private final AssessmentTokenService tokenService;
    private final JdbcTemplate jdbcTemplate;
    private final CustomerPortalRateLimiter rateLimiter;

    public PublicAssessmentController(
        AssessmentTokenService tokenService,
        JdbcTemplate jdbcTemplate,
        CustomerPortalRateLimiter rateLimiter
    ) {
        this.tokenService = tokenService;
        this.jdbcTemplate = jdbcTemplate;
        this.rateLimiter = rateLimiter;
    }

    public record PublicFormMetadataResponse(
        boolean valid,
        String formType,
        String customerFirstName,
        String rejectionReason
    ) {}

    public record PublicAnamnesisSubmission(
        @NotBlank @Size(min = 2, max = 300) String mainObjective,
        @Size(max = 1000) String priorExerciseHistory,
        @Size(max = 1500) String injuriesPainRestrictions,
        @Size(max = 1500) String healthConditions,
        @Size(max = 1000) String safetyMedications,
        @Size(max = 2000) String additionalNotes,
        boolean privacyConsent
    ) {}

    public record PublicCheckinSubmission(
        @DecimalMin("20.0") @DecimalMax("400.0") BigDecimal weightKg,
        @NotBlank @Pattern(regexp = "BAIXA|REGULAR|BOA|EXCELENTE") String disposition,
        @NotBlank @Pattern(regexp = "NAO_CONSEGUI|MENOS_PLANEJADO|CONFORME_PLANEJADO") String workoutFrequency,
        @NotBlank @Pattern(regexp = "PRECISO_MELHORAR|REGULAR|BOA") String dietPerception,
        boolean painReported,
        @Size(max = 1200) String painNotes,
        @Size(max = 2000) String mainDifficulty,
        @DecimalMin("20.0") @DecimalMax("250.0") BigDecimal waistCm,
        @DecimalMin("20.0") @DecimalMax("250.0") BigDecimal abdomenCm,
        @DecimalMin("20.0") @DecimalMax("250.0") BigDecimal hipCm,
        @DecimalMin("5.0") @DecimalMax("100.0") BigDecimal armCm,
        @DecimalMin("10.0") @DecimalMax("150.0") BigDecimal thighCm,
        boolean privacyConsent
    ) {}

    @GetMapping("/{rawToken}")
    public ResponseEntity<PublicFormMetadataResponse> getFormMetadata(
        @PathVariable String rawToken,
        HttpServletRequest request
    ) {
        enforcePublicRateLimits(rawToken, request, false);
        HttpHeaders headers = createNoStoreHeaders();
        var validation = tokenService.validateToken(rawToken);

        if (!validation.valid()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .headers(headers)
                .body(new PublicFormMetadataResponse(false, null, null, validation.rejectionReason()));
        }

        return ResponseEntity.ok()
            .headers(headers)
            .body(new PublicFormMetadataResponse(true, validation.formType(), validation.customerFirstName(), null));
    }

    @PostMapping("/{rawToken}/anamnesis")
    @Transactional
    public ResponseEntity<Map<String, String>> submitAnamnesis(
        @PathVariable String rawToken,
        @Valid @RequestBody PublicAnamnesisSubmission submission,
        HttpServletRequest request
    ) {
        enforcePublicRateLimits(rawToken, request, true);
        HttpHeaders headers = createNoStoreHeaders();
        var validation = tokenService.validateToken(rawToken);

        if (!validation.valid()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .headers(headers)
                .body(Map.of("error", validation.rejectionReason()));
        }

        if (!submission.privacyConsent()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .headers(headers)
                .body(Map.of("error", "É necessário concordar com os termos de consentimento e privacidade."));
        }

        if (!tokenService.consumeToken(validation.tokenId(), "ANAMNESIS")) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                .headers(headers)
                .body(Map.of("error", "Este link já foi utilizado, expirou ou não corresponde a este formulário."));
        }

        // Claim the single-use token before any write; the enclosing transaction rolls
        // the claim back if persistence fails.
        UUID anamnesisId = UUID.randomUUID();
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
            anamnesisId, validation.tenantId(), validation.customerId(),
            submission.mainObjective().trim(),
            submission.priorExerciseHistory(),
            submission.injuriesPainRestrictions(),
            submission.healthConditions(),
            submission.safetyMedications(),
            submission.additionalNotes()
        );

        log.info("Public anamnesis submitted successfully for customer {}", validation.customerId());
        return ResponseEntity.ok().headers(headers).body(Map.of("status", "success", "message", "Anamnese enviada com sucesso ao Studio RK!"));
    }

    @PostMapping("/{rawToken}/checkin")
    @Transactional
    public ResponseEntity<Map<String, String>> submitCheckin(
        @PathVariable String rawToken,
        @Valid @RequestBody PublicCheckinSubmission submission,
        HttpServletRequest request
    ) {
        enforcePublicRateLimits(rawToken, request, true);
        HttpHeaders headers = createNoStoreHeaders();
        var validation = tokenService.validateToken(rawToken);

        if (!validation.valid()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .headers(headers)
                .body(Map.of("error", validation.rejectionReason()));
        }

        if (!submission.privacyConsent()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .headers(headers)
                .body(Map.of("error", "É necessário concordar com os termos de consentimento e privacidade."));
        }

        if (submission.painReported() && (submission.painNotes() == null || submission.painNotes().isBlank())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .headers(headers)
                .body(Map.of("error", "Informe o local e os detalhes do desconforto relatado."));
        }

        if (!tokenService.consumeToken(validation.tokenId(), "CHECKIN")) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                .headers(headers)
                .body(Map.of("error", "Este link já foi utilizado, expirou ou não corresponde a este formulário."));
        }

        // Claim before writing so concurrent submissions cannot both be accepted.
        // The transaction rolls back the token claim if any subsequent insert fails.
        int energyLevel = mapDispositionToEnergy(submission.disposition());
        int trainingAdherence = mapFrequencyToAdherence(submission.workoutFrequency());
        int nutritionAdherence = mapDietToAdherence(submission.dietPerception());

        UUID checkinId = UUID.randomUUID();
        LocalDate today = LocalDate.now();

        // 1. Save wellness check-in
        jdbcTemplate.update("""
            INSERT INTO public.trainer_wellness_checkins (
                id, tenant_id, customer_id, checked_at, energy_level, sleep_quality,
                training_adherence_pct, nutrition_adherence_pct, soreness_level,
                pain_reported, pain_notes, general_notes, created_at
            ) VALUES (?, ?, ?, ?, ?, 3, ?, ?, ?, ?, ?, ?, now())
            ON CONFLICT (tenant_id, customer_id, checked_at) DO UPDATE SET
                energy_level = EXCLUDED.energy_level,
                training_adherence_pct = EXCLUDED.training_adherence_pct,
                nutrition_adherence_pct = EXCLUDED.nutrition_adherence_pct,
                pain_reported = EXCLUDED.pain_reported,
                pain_notes = EXCLUDED.pain_notes,
                general_notes = EXCLUDED.general_notes
            """,
            checkinId, validation.tenantId(), validation.customerId(),
            Date.valueOf(today), energyLevel, trainingAdherence, nutritionAdherence,
            submission.painReported() ? 4 : 1,
            submission.painReported() ? submission.painNotes() : null,
            submission.mainDifficulty()
        );

        // 2. If weight or circumferences were updated, record an assessment entry
        if (submission.weightKg() != null && submission.weightKg().compareTo(BigDecimal.ZERO) > 0) {
            UUID assessmentId = UUID.randomUUID();
            jdbcTemplate.update("""
                INSERT INTO public.trainer_physical_assessments (
                    id, tenant_id, customer_id, assessed_at, weight_kg,
                    waist_cm, abdomen_cm, hip_cm, arm_right_cm, arm_left_cm,
                    thigh_right_cm, thigh_left_cm, assessment_type, summary_notes, created_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'FORTNIGHTLY_UPDATE', ?, now())
                """,
                assessmentId, validation.tenantId(), validation.customerId(),
                Date.valueOf(today), submission.weightKg(),
                submission.waistCm(), submission.abdomenCm(), submission.hipCm(),
                submission.armCm(), submission.armCm(),
                submission.thighCm(), submission.thighCm(),
                "Atualização quinzenal de peso e medidas pelo formulário público do aluno."
            );
        }

        log.info("Public checkin submitted successfully for customer {}", validation.customerId());
        return ResponseEntity.ok().headers(headers).body(Map.of("status", "success", "message", "Acompanhamento quinzenal registrado com sucesso no Studio RK!"));
    }

    private void enforcePublicRateLimits(String rawToken, HttpServletRequest request, boolean submission) {
        String remoteAddress = request.getRemoteAddr();
        String clientIdentity = remoteAddress == null || remoteAddress.isBlank() ? "unknown" : remoteAddress.trim();

        // The limiter hashes identities before persistence; neither IP nor bearer token is stored in clear text.
        rateLimiter.enforce(
            "public-assessment-ip",
            clientIdentity,
            submission ? 20 : 40,
            Duration.ofMinutes(15)
        );

        if (rawToken != null && !rawToken.isBlank()) {
            rateLimiter.enforce(
                "public-assessment-token",
                rawToken,
                submission ? 5 : 8,
                Duration.ofHours(1)
            );
        }
    }

    private HttpHeaders createNoStoreHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
        headers.set("Pragma", "no-cache");
        headers.set("Expires", "0");
        return headers;
    }

    private int mapDispositionToEnergy(String disp) {
        if (disp == null) return 3;
        return switch (disp.toUpperCase(Locale.ROOT)) {
            case "EXCELENTE" -> 5;
            case "BOA" -> 4;
            case "REGULAR" -> 3;
            case "BAIXA" -> 1;
            default -> 3;
        };
    }

    private int mapFrequencyToAdherence(String freq) {
        if (freq == null) return 80;
        return switch (freq.toUpperCase(Locale.ROOT)) {
            case "CONFORME_PLANEJADO" -> 100;
            case "MENOS_PLANEJADO" -> 60;
            case "NAO_CONSEGUI" -> 0;
            default -> 75;
        };
    }

    private int mapDietToAdherence(String diet) {
        if (diet == null) return 80;
        return switch (diet.toUpperCase(Locale.ROOT)) {
            case "BOA" -> 90;
            case "REGULAR" -> 65;
            case "PRECISO_MELHORAR" -> 40;
            default -> 70;
        };
    }
}
