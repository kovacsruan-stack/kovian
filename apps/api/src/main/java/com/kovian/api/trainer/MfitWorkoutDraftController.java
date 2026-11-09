package com.kovian.api.trainer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import com.kovian.api.tenant.TenantTransactionExecutor;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.CurrentSecurityContext;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/**
 * Tenant-scoped local draft API. It never calls MFIT and cannot perform provider
 * preview/confirmation until the official backend adapter is homologated.
 */
@RestController
@RequestMapping("/api/tenants/{tenantSlug}/trainer/mfit/workouts")
public class MfitWorkoutDraftController {
    private static final Set<String> WRITE_ROLES = Set.of("OWNER", "ADMIN", "MANAGER", "STAFF");
    private static final Set<String> EDITABLE_STATES = Set.of("DRAFT", "VALIDATED", "NEEDS_CLARIFICATION", "PREVIEW_EXPIRED");

    private final JdbcTemplate jdbc;
    private final TenantTransactionExecutor tenantTransactions;
    private final ObjectMapper objectMapper;

    public MfitWorkoutDraftController(
        JdbcTemplate jdbc,
        TenantTransactionExecutor tenantTransactions,
        ObjectMapper objectMapper
    ) {
        this.jdbc = jdbc;
        this.tenantTransactions = tenantTransactions;
        this.objectMapper = objectMapper;
    }

    @PostMapping("/drafts")
    @ResponseStatus(HttpStatus.CREATED)
    public WorkoutDraftView create(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
        @PathVariable String tenantSlug,
        @Valid @RequestBody CreateWorkoutDraftRequest request
    ) {
        return tenantTransactions.executeForTenant(authentication, tenantSlug, membership -> {
            requireWriter(membership);
            boolean customerExists = Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM customers WHERE tenant_id = ? AND id = ?)",
                Boolean.class, membership.tenantId(), request.customerId()
            ));
            if (!customerExists) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Student not found in this workspace.");
            }
            UUID id = UUID.randomUUID();
            String planJson = writeJson(request.workoutPlan());
            jdbc.update("""
                INSERT INTO mfit_workout_drafts
                    (id, tenant_id, customer_id, created_by_membership_id, updated_by_membership_id,
                     name, workout_plan, workflow_state, revision)
                VALUES (?, ?, ?, ?, ?, ?, ?::jsonb, 'DRAFT', 1)
                """,
                id, membership.tenantId(), request.customerId(), membership.membershipId(),
                membership.membershipId(), request.name().trim(), planJson
            );
            audit(membership, id, "DRAFT_CREATED", 1);
            return findDraft(membership, id);
        });
    }

    @GetMapping("/{draftId}")
    public WorkoutDraftView get(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
        @PathVariable String tenantSlug,
        @PathVariable UUID draftId
    ) {
        return tenantTransactions.executeForTenant(authentication, tenantSlug,
            membership -> findDraft(membership, draftId));
    }

    @GetMapping("/drafts")
    public List<WorkoutDraftView> list(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
        @PathVariable String tenantSlug,
        @RequestParam(defaultValue = "50") int limit,
        @RequestParam(defaultValue = "0") int offset
    ) {
        if (limit < 1 || limit > 100 || offset < 0 || offset > 10_000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid pagination bounds.");
        }
        return tenantTransactions.executeForTenant(authentication, tenantSlug, membership -> {
            requireWriter(membership);
            List<UUID> ids = jdbc.query("""
                SELECT id FROM mfit_workout_drafts
                 WHERE tenant_id = ?
                 ORDER BY updated_at DESC, id DESC
                 LIMIT ? OFFSET ?
                """, (rs, row) -> rs.getObject("id", UUID.class),
                membership.tenantId(), limit, offset);
            return ids.stream().map(id -> findDraft(membership, id)).toList();
        });
    }

    @PutMapping("/drafts/{draftId}")
    public WorkoutDraftView update(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
        @PathVariable String tenantSlug,
        @PathVariable UUID draftId,
        @Valid @RequestBody UpdateWorkoutDraftRequest request
    ) {
        return tenantTransactions.executeForTenant(authentication, tenantSlug, membership -> {
            requireWriter(membership);
            WorkoutDraftView current = findDraft(membership, draftId);
            if (current.revision() != request.expectedRevision()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Draft revision changed; reload before editing.");
            }
            if (!EDITABLE_STATES.contains(current.workflowState())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "This workflow state cannot be edited.");
            }
            String planJson = writeJson(request.workoutPlan());
            int updated = jdbc.update("""
                UPDATE mfit_workout_drafts
                   SET name = ?, workout_plan = ?::jsonb, workflow_state = 'DRAFT',
                       revision = revision + 1, content_sha256 = NULL,
                       provider_operation_id = NULL, provider_preview_expires_at = NULL,
                       provider_confirmation_token_ciphertext = NULL,
                       authorized_by_membership_id = NULL, authorized_at = NULL,
                       confirmation_idempotency_key = NULL, last_error_code = NULL,
                       updated_by_membership_id = ?, updated_at = now()
                 WHERE tenant_id = ? AND id = ? AND revision = ?
                """,
                request.name().trim(), planJson, membership.membershipId(),
                membership.tenantId(), draftId, request.expectedRevision()
            );
            if (updated != 1) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Draft changed during update; reload and retry.");
            }
            audit(membership, draftId, "DRAFT_UPDATED_PREVIEW_INVALIDATED", current.revision() + 1);
            return findDraft(membership, draftId);
        });
    }

    @PostMapping("/drafts/{draftId}/validate")
    public WorkoutDraftView validate(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
        @PathVariable String tenantSlug,
        @PathVariable UUID draftId,
        @RequestParam int expectedRevision
    ) {
        return tenantTransactions.executeForTenant(authentication, tenantSlug, membership -> {
            requireWriter(membership);
            WorkoutDraftView current = findDraft(membership, draftId);
            if (current.revision() != expectedRevision) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Draft revision changed; reload before validating.");
            }
            validateWorkoutPlan(current.workoutPlan());
            String hash = sha256(writeJson(current.workoutPlan()));
            int updated = jdbc.update("""
                UPDATE mfit_workout_drafts
                   SET workflow_state = 'VALIDATED', content_sha256 = ?, updated_at = now()
                 WHERE tenant_id = ? AND id = ? AND revision = ?
                   AND workflow_state IN ('DRAFT', 'VALIDATED', 'NEEDS_CLARIFICATION', 'PREVIEW_EXPIRED')
                """, hash, membership.tenantId(), draftId, expectedRevision);
            if (updated != 1) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Draft is no longer eligible for validation.");
            }
            audit(membership, draftId, "DRAFT_VALIDATED", current.revision());
            return findDraft(membership, draftId);
        });
    }

    @PostMapping("/drafts/{draftId}/preview")
    public ProviderUnavailableView preview(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
        @PathVariable String tenantSlug,
        @PathVariable UUID draftId
    ) {
        tenantTransactions.executeForTenant(authentication, tenantSlug, membership -> {
            requireWriter(membership);
            findDraft(membership, draftId);
            return null;
        });
        throw new ResponseStatusException(
            HttpStatus.SERVICE_UNAVAILABLE,
            "MFIT backend adapter is not connected. No provider preview was executed."
        );
    }

    private WorkoutDraftView findDraft(TenantMembership membership, UUID id) {
        return jdbc.query("""
            SELECT id, customer_id, name, workflow_state, workout_plan::text AS workout_plan,
                   revision, content_sha256, created_at, updated_at
              FROM mfit_workout_drafts
             WHERE tenant_id = ? AND id = ?
            """, rs -> {
                if (!rs.next()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Workout draft not found.");
                try {
                    return new WorkoutDraftView(
                        rs.getObject("id", UUID.class),
                        rs.getObject("customer_id", UUID.class),
                        rs.getString("name"),
                        rs.getString("workflow_state"),
                        objectMapper.readTree(rs.getString("workout_plan")),
                        rs.getInt("revision"),
                        rs.getString("content_sha256"),
                        rs.getObject("created_at", java.time.OffsetDateTime.class),
                        rs.getObject("updated_at", java.time.OffsetDateTime.class)
                    );
                } catch (Exception exception) {
                    throw new IllegalStateException("Stored workout draft is not valid JSON.", exception);
                }
            }, membership.tenantId(), id);
    }

    private void validateWorkoutPlan(JsonNode plan) {
        if (plan == null || !plan.isObject()) bad("workoutPlan must be a JSON object.");
        if (!hasText(plan, "name")) bad("workoutPlan.name is required.");
        if (!oneOf(plan, "goal", Set.of(
            "hypertrophy", "fat_reduction", "fat_reduction_and_hypertrophy",
            "definition", "conditioning", "quality_of_life"
        ))) bad("workoutPlan.goal is not supported.");
        if (!oneOf(plan, "difficulty", Set.of("beginner", "intermediate", "advanced", "adaptation"))) {
            bad("workoutPlan.difficulty is not supported.");
        }
        if (!oneOf(plan, "schedule_type", Set.of("weekday", "numeric"))) {
            bad("workoutPlan.schedule_type must be weekday or numeric.");
        }
        java.time.LocalDate startDate = parseDate(plan, "start_date");
        boolean hasDuration = positiveInteger(plan, "duration_weeks");
        boolean hasEndDate = hasText(plan, "end_date");
        if (hasDuration == hasEndDate) {
            bad("Provide exactly one of duration_weeks or end_date.");
        }
        if (hasEndDate && !parseDate(plan, "end_date").isAfter(startDate)) {
            bad("end_date must be later than start_date.");
        }

        JsonNode sessions = plan.get("sessions");
        if (sessions == null || !sessions.isArray() || sessions.isEmpty() || sessions.size() > 14) {
            bad("workoutPlan.sessions must contain between 1 and 14 sessions.");
        }
        for (JsonNode session : sessions) {
            if (!session.isObject() || !hasText(session, "name") || !hasText(session, "day")) {
                bad("Every session requires a name and day.");
            }
            if ("numeric".equals(plan.get("schedule_type").asText())) {
                JsonNode day = session.get("day");
                if (day == null || !day.canConvertToInt() || day.asInt() < 1 || day.asInt() > 7) {
                    bad("Numeric schedule sessions must use a day value between 1 and 7.");
                }
            }
            if (!session.has("circuit") || !session.get("circuit").isBoolean()) {
                bad("Every session requires a boolean circuit value.");
            }
            JsonNode exercises = session.get("exercises");
            if (exercises == null || !exercises.isArray() || exercises.isEmpty()) {
                bad("Every session must contain at least one exercise.");
            }
            for (JsonNode exercise : exercises) {
                if (!exercise.isObject() || (!hasText(exercise, "exercise_name") && !hasText(exercise, "exercise_id"))) {
                    bad("Every exercise requires exercise_name or exercise_id.");
                }
                boolean hasPreset = hasText(exercise, "preset_name");
                JsonNode prescriptions = exercise.get("prescriptions");
                if (!hasPreset && (prescriptions == null || !prescriptions.isArray()
                    || prescriptions.isEmpty() || prescriptions.size() > 12)) {
                    bad("Every exercise requires a preset or between 1 and 12 prescription rows.");
                }
                if (prescriptions != null && prescriptions.isArray()) {
                    for (JsonNode prescription : prescriptions) {
                        if (!prescription.isObject() || !positiveInteger(prescription, "set_count")
                            || prescription.get("set_count").asInt() > 20) {
                            bad("Every prescription requires set_count between 1 and 20.");
                        }
                        if (!hasText(prescription, "repetitions")) {
                            bad("Every prescription requires a repetitions target.");
                        }
                        JsonNode rest = prescription.get("rest_seconds");
                        if (rest != null && (!rest.canConvertToInt() || rest.asInt() < 0 || rest.asInt() > 3600)) {
                            bad("rest_seconds must be between 0 and 3600.");
                        }
                    }
                }
            }
        }
    }

    private static boolean oneOf(JsonNode node, String field, Set<String> allowed) {
        return hasText(node, field) && allowed.contains(node.get(field).asText());
    }

    private static java.time.LocalDate parseDate(JsonNode node, String field) {
        if (!hasText(node, field)) bad(field + " is required and must use YYYY-MM-DD.");
        try {
            return java.time.LocalDate.parse(node.get(field).asText());
        } catch (java.time.DateTimeException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " must use YYYY-MM-DD.");
        }
    }

    private void audit(TenantMembership membership, UUID draftId, String action, int revision) {
        jdbc.update("""
            INSERT INTO mfit_workout_audit_events
                (tenant_id, draft_id, actor_membership_id, action, revision)
            VALUES (?, ?, ?, ?, ?)
            """, membership.tenantId(), draftId, membership.membershipId(), action, revision);
    }

    private static boolean hasText(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value != null && value.isValueNode() && !value.asText().isBlank();
    }

    private static boolean positiveInteger(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value != null && value.canConvertToInt() && value.asInt() > 0;
    }

    private static void requireWriter(TenantMembership membership) {
        if (!WRITE_ROLES.contains(membership.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Your workspace role cannot modify workout drafts.");
        }
    }

    private static void bad(String message) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private String writeJson(JsonNode value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Workout plan is not valid JSON.", exception);
        }
    }

    private static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available.", exception);
        }
    }

    public record CreateWorkoutDraftRequest(
        @NotNull UUID customerId,
        @NotBlank @Size(max = 180) String name,
        @NotNull JsonNode workoutPlan
    ) {}

    public record UpdateWorkoutDraftRequest(
        @Min(1) int expectedRevision,
        @NotBlank @Size(max = 180) String name,
        @NotNull JsonNode workoutPlan
    ) {}

    public record WorkoutDraftView(
        UUID id, UUID customerId, String name, String workflowState, JsonNode workoutPlan,
        int revision, String contentSha256,
        java.time.OffsetDateTime createdAt, java.time.OffsetDateTime updatedAt
    ) {}

    public record ProviderUnavailableView(String status, String message) {}
}
