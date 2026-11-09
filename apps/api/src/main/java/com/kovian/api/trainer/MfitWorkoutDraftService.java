package com.kovian.api.trainer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import com.kovian.api.tenant.TenantTransactionExecutor;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
 * Tenant-scoped local draft lifecycle. This service never calls MFIT.
 * Provider preview/confirmation are deliberately separate phases.
 */
@Service
public class MfitWorkoutDraftService {
    private static final Set<String> WRITE_ROLES = Set.of("OWNER", "ADMIN", "MANAGER", "STAFF");
    private static final Set<String> GOALS = Set.of(
        "hypertrophy", "fat_reduction", "fat_reduction_and_hypertrophy",
        "definition", "conditioning", "quality_of_life"
    );
    private static final Set<String> DIFFICULTIES = Set.of("beginner", "intermediate", "advanced", "adaptation");
    private static final Set<String> SCHEDULE_TYPES = Set.of("weekday", "numeric");

    private final JdbcTemplate jdbc;
    private final TenantTransactionExecutor tenantTransactions;
    private final ObjectMapper mapper;

    public MfitWorkoutDraftService(
            JdbcTemplate jdbc,
            TenantTransactionExecutor tenantTransactions,
            ObjectMapper mapper) {
        this.jdbc = jdbc;
        this.tenantTransactions = tenantTransactions;
        this.mapper = mapper;
    }

    public DraftView create(JwtAuthenticationToken authentication, String tenantSlug, String clientName, JsonNode plan) {
        validateClientName(clientName);
        validatePlanOrThrow(plan);
        return tenantTransactions.executeForTenant(authentication, tenantSlug, membership -> {
            requireWriteRole(membership);
            UUID id = UUID.randomUUID();
            String json = serialize(plan);
            String hash = sha256(json);
            jdbc.update("""
                INSERT INTO public.mfit_workout_drafts
                    (id, tenant_id, actor_membership_id, client_name, state, plan, plan_sha256)
                VALUES (?, ?, ?, ?, 'DRAFT', ?::jsonb, ?)
                """, id, membership.tenantId(), membership.membershipId(), clientName.trim(), json, hash);
            appendAudit(membership, "MFIT_WORKOUT_DRAFT_CREATED", id, hash);
            return readDraft(membership.tenantId(), id);
        });
    }

    public DraftView get(JwtAuthenticationToken authentication, String tenantSlug, UUID draftId) {
        return tenantTransactions.executeForTenant(authentication, tenantSlug, membership ->
            readDraft(membership.tenantId(), draftId));
    }

    public DraftView update(
            JwtAuthenticationToken authentication, String tenantSlug, UUID draftId,
            String clientName, JsonNode plan) {
        validateClientName(clientName);
        validatePlanOrThrow(plan);
        return tenantTransactions.executeForTenant(authentication, tenantSlug, membership -> {
            requireWriteRole(membership);
            String json = serialize(plan);
            int changed = jdbc.update("""
                UPDATE public.mfit_workout_drafts
                   SET client_name = ?, plan = ?::jsonb, plan_sha256 = ?,
                       state = 'DRAFT', updated_at = now()
                 WHERE tenant_id = ? AND id = ?
                   AND state IN ('DRAFT', 'VALIDATED', 'NEEDS_CLARIFICATION')
                """, clientName.trim(), json, sha256(json), membership.tenantId(), draftId);
            if (changed == 0) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Draft not found or cannot be edited.");
            }
            appendAudit(membership, "MFIT_WORKOUT_DRAFT_UPDATED", draftId, sha256(json));
            return readDraft(membership.tenantId(), draftId);
        });
    }

    public ValidationResult validate(JwtAuthenticationToken authentication, String tenantSlug, UUID draftId) {
        return tenantTransactions.executeForTenant(authentication, tenantSlug, membership -> {
            requireWriteRole(membership);
            DraftView draft = readDraft(membership.tenantId(), draftId);
            List<String> errors = validatePlan(draft.plan());
            String nextState = errors.isEmpty() ? "VALIDATED" : "DRAFT";
            jdbc.update("""
                UPDATE public.mfit_workout_drafts
                   SET state = ?, updated_at = now()
                 WHERE tenant_id = ? AND id = ?
                """, nextState, membership.tenantId(), draftId);
            appendAudit(membership,
                errors.isEmpty() ? "MFIT_WORKOUT_DRAFT_VALIDATED" : "MFIT_WORKOUT_DRAFT_VALIDATION_FAILED",
                draftId, draft.planSha256());
            return new ValidationResult(draftId, errors.isEmpty(), nextState, errors, draft.planSha256());
        });
    }

    private void appendAudit(TenantMembership membership, String action, UUID draftId, String planHash) {
        jdbc.update("""
            INSERT INTO public.tenant_audit_events
                (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)
            VALUES (?, ?, ?, 'MFIT_WORKOUT_DRAFT', ?, jsonb_build_object('planSha256', ?))
            """, membership.tenantId(), membership.membershipId(), action, draftId, planHash);
    }

    private DraftView readDraft(UUID tenantId, UUID draftId) {
        List<DraftView> rows = jdbc.query("""
            SELECT id, client_name, state, plan::text AS plan_json, plan_sha256, created_at, updated_at
              FROM public.mfit_workout_drafts
             WHERE tenant_id = ? AND id = ?
            """, (rs, row) -> new DraftView(
                rs.getObject("id", UUID.class),
                rs.getString("client_name"),
                rs.getString("state"),
                parse(rs.getString("plan_json")),
                rs.getString("plan_sha256").trim(),
                rs.getObject("created_at", OffsetDateTime.class),
                rs.getObject("updated_at", OffsetDateTime.class)
            ), tenantId, draftId);
        if (rows.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Workout draft not found.");
        }
        return rows.get(0);
    }

    private void requireWriteRole(TenantMembership membership) {
        if (!WRITE_ROLES.contains(membership.role())) {
            throw new AccessDeniedException("This workspace role cannot manage workout drafts.");
        }
    }

    private static void validateClientName(String clientName) {
        if (clientName == null || clientName.isBlank() || clientName.trim().length() > 180) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "clientName must contain 1 to 180 characters.");
        }
    }

    private void validatePlanOrThrow(JsonNode plan) {
        List<String> errors = validatePlan(plan);
        if (!errors.isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid workout plan: " + String.join(" ", errors)
            );
        }
    }

    private List<String> validatePlan(JsonNode plan) {
        List<String> errors = new ArrayList<>();
        if (plan == null || !plan.isObject()) {
            errors.add("plan must be a JSON object.");
            return errors;
        }
        if (plan.toString().length() > 262_144) {
            errors.add("plan must not exceed 256 KB.");
            return errors;
        }
        requireText(plan, "name", errors);
        requireAllowed(plan, "goal", GOALS, errors);
        requireAllowed(plan, "difficulty", DIFFICULTIES, errors);
        requireAllowed(plan, "schedule_type", SCHEDULE_TYPES, errors);
        requireText(plan, "start_date", errors);

        boolean hasDuration = plan.hasNonNull("duration_weeks");
        boolean hasEndDate = plan.hasNonNull("end_date");
        if (hasDuration == hasEndDate) {
            errors.add("Provide exactly one of duration_weeks or end_date.");
        }
        if (hasDuration && (!plan.get("duration_weeks").canConvertToInt()
                || plan.get("duration_weeks").asInt() < 1 || plan.get("duration_weeks").asInt() > 104)) {
            errors.add("duration_weeks must be between 1 and 104.");
        }
        if (hasEndDate && !plan.get("end_date").isTextual()) {
            errors.add("end_date must be a date string.");
        }

        JsonNode sessions = plan.get("sessions");
        if (sessions == null || !sessions.isArray() || sessions.isEmpty() || sessions.size() > 14) {
            errors.add("sessions must contain between 1 and 14 sessions.");
            return errors;
        }
        for (int i = 0; i < sessions.size(); i++) {
            JsonNode session = sessions.get(i);
            String prefix = "sessions[" + i + "]";
            if (!session.isObject()) {
                errors.add(prefix + " must be an object.");
                continue;
            }
            requireText(session, "name", prefix + ".", errors);
            requireText(session, "day", prefix + ".", errors);
            if (!session.has("circuit") || !session.get("circuit").isBoolean()) {
                errors.add(prefix + ".circuit must be a boolean.");
            }
            JsonNode exercises = session.get("exercises");
            if (exercises == null || !exercises.isArray() || exercises.isEmpty() || exercises.size() > 100) {
                errors.add(prefix + ".exercises must contain between 1 and 100 exercises.");
                continue;
            }
            for (int e = 0; e < exercises.size(); e++) {
                JsonNode exercise = exercises.get(e);
                String exercisePrefix = prefix + ".exercises[" + e + "]";
                if (!exercise.isObject()) {
                    errors.add(exercisePrefix + " must be an object.");
                    continue;
                }
                boolean hasName = isText(exercise.get("exercise_name"));
                boolean hasId = isText(exercise.get("exercise_id"));
                if (!hasName && !hasId) errors.add(exercisePrefix + " requires exercise_name or exercise_id.");
                boolean hasPreset = isText(exercise.get("preset_name"));
                JsonNode prescriptions = exercise.get("prescriptions");
                if (!hasPreset && (prescriptions == null || !prescriptions.isArray()
                        || prescriptions.isEmpty() || prescriptions.size() > 12)) {
                    errors.add(exercisePrefix + " requires preset_name or 1 to 12 prescription rows.");
                }
                if (prescriptions != null && prescriptions.isArray()) {
                    for (int p = 0; p < prescriptions.size(); p++) {
                        JsonNode prescription = prescriptions.get(p);
                        if (!prescription.isObject()) {
                            errors.add(exercisePrefix + ".prescriptions[" + p + "] must be an object.");
                            continue;
                        }
                        JsonNode setCount = prescription.get("set_count");
                        if (setCount == null || !setCount.canConvertToInt()
                                || setCount.asInt() < 1 || setCount.asInt() > 20) {
                            errors.add(exercisePrefix + ".prescriptions[" + p + "].set_count must be 1 to 20.");
                        }
                    }
                }
            }
        }
        return errors;
    }

    private static void requireText(JsonNode node, String field, List<String> errors) {
        requireText(node, field, "", errors);
    }

    private static void requireText(JsonNode node, String field, String prefix, List<String> errors) {
        if (!isText(node.get(field))) errors.add(prefix + field + " is required.");
    }

    private static void requireAllowed(JsonNode node, String field, Set<String> allowed, List<String> errors) {
        JsonNode value = node.get(field);
        if (!isText(value) || !allowed.contains(value.asText())) {
            errors.add(field + " must be one of: " + String.join(", ", allowed) + ".");
        }
    }

    private static boolean isText(JsonNode node) {
        return node != null && node.isTextual() && !node.asText().isBlank();
    }

    private String serialize(JsonNode plan) {
        try {
            return mapper.writeValueAsString(plan);
        } catch (Exception exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Workout plan could not be serialized.");
        }
    }

    private JsonNode parse(String json) {
        try {
            return mapper.readTree(json);
        } catch (Exception exception) {
            throw new IllegalStateException("Persisted workout draft contains invalid JSON.", exception);
        }
    }

    private static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable.", exception);
        }
    }

    public record DraftView(
        UUID id, String clientName, String state, JsonNode plan, String planSha256,
        OffsetDateTime createdAt, OffsetDateTime updatedAt
    ) {}

    public record ValidationResult(UUID draftId, boolean valid, String state, List<String> errors, String planSha256) {}
}
