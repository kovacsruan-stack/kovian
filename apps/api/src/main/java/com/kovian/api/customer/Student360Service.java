package com.kovian.api.customer;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kovian.api.customer.Student360DTOs.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class Student360Service {

    private static final Logger log = LoggerFactory.getLogger(Student360Service.class);
    private static final TypeReference<List<String>> STRING_LIST_REF = new TypeReference<>() {};

    private final JdbcTemplate jdbc;
    private final ObjectMapper objectMapper;

    public Student360Service(JdbcTemplate jdbc, ObjectMapper objectMapper) {
        this.jdbc = jdbc;
        this.objectMapper = objectMapper;
    }

    public Student360View getStudent360(UUID tenantId, UUID customerId, String tenantSlug) {
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);

        ProfileSection profile = buildProfileSection(tenantId, customerId);
        SchedulingSection scheduling = buildSchedulingSection(tenantId, customerId);
        TrainingSection training = buildTrainingSection(tenantId, customerId);
        AssessmentsSection assessments = buildAssessmentsSection(tenantId, customerId);
        NutritionSection nutrition = buildNutritionSection(tenantId, customerId);
        FinanceSection finance = buildFinanceSection(tenantId, customerId);
        CommunicationSection communication = buildCommunicationSection(tenantId, customerId);
        AiSection ai = buildAiSection(tenantId, customerId, assessments, scheduling);
        List<TimelineItem> timeline = buildTimeline(tenantId, customerId);

        return new Student360View(
            customerId.toString(),
            tenantSlug,
            now,
            profile,
            scheduling,
            training,
            assessments,
            nutrition,
            finance,
            communication,
            ai,
            timeline
        );
    }

    private ProfileSection buildProfileSection(UUID tenantId, UUID customerId) {
        try {
            return jdbc.query("""
                SELECT c.id, c.full_name, c.email, c.phone, c.status, c.notes, c.created_at,
                       COALESCE(p.training_goal, '') AS training_goal,
                       COALESCE(p.experience_level, '') AS experience_level,
                       (SELECT count(*) FROM customer_guardians g WHERE g.tenant_id = c.tenant_id AND g.student_id = c.id) AS guardians_count
                  FROM customers c
                  LEFT JOIN trainer_student_profiles p ON p.tenant_id = c.tenant_id AND p.customer_id = c.id
                 WHERE c.tenant_id = ? AND c.id = ?
                """, (rs, rowNum) -> {
                    OffsetDateTime enrolled = toOffsetDateTime(rs, "created_at");
                    int guardians = rs.getInt("guardians_count");
                    String goal = rs.getString("training_goal");
                    String exp = rs.getString("experience_level");
                    return new ProfileSection(
                        SectionStatus.AVAILABLE,
                        rs.getObject("id", UUID.class).toString(),
                        rs.getString("full_name"),
                        rs.getString("email"),
                        rs.getString("phone"),
                        rs.getString("status"),
                        rs.getString("notes"),
                        enrolled,
                        guardians,
                        goal == null || goal.isBlank() ? null : goal,
                        exp == null || exp.isBlank() ? null : exp
                    );
                }, tenantId, customerId).stream().findFirst()
                .orElse(ProfileSection.empty(customerId.toString()));
        } catch (Exception ex) {
            log.warn("Erro ao carregar perfil do aluno {} no tenant {}", customerId, tenantId, ex);
            return ProfileSection.unavailable(customerId.toString());
        }
    }

    private SchedulingSection buildSchedulingSection(UUID tenantId, UUID customerId) {
        try {
            Integer monthlyTarget = jdbc.query("""
                SELECT monthly_class_target
                  FROM membership_contracts
                 WHERE tenant_id = ? AND customer_id = ? AND status = 'ACTIVE'
                 ORDER BY created_at DESC LIMIT 1
                """, rs -> rs.next() ? rs.getInt("monthly_class_target") : 0, tenantId, customerId);

            Integer attended = jdbc.query("""
                SELECT count(*)
                  FROM session_enrollments
                 WHERE tenant_id = ? AND customer_id = ? AND status = 'ATTENDED'
                   AND created_at >= date_trunc('month', CURRENT_DATE)
                """, rs -> rs.next() ? rs.getInt(1) : 0, tenantId, customerId);

            Integer missed = jdbc.query("""
                SELECT count(*)
                  FROM session_enrollments
                 WHERE tenant_id = ? AND customer_id = ? AND status IN ('CANCELLED', 'NO_SHOW')
                   AND created_at >= date_trunc('month', CURRENT_DATE)
                """, rs -> rs.next() ? rs.getInt(1) : 0, tenantId, customerId);

            Integer makeupCredits = jdbc.query("""
                SELECT balance
                  FROM customer_makeup_credits
                 WHERE tenant_id = ? AND customer_id = ?
                """, rs -> rs.next() ? rs.getInt("balance") : 0, tenantId, customerId);

            List<UpcomingSessionItem> upcoming = jdbc.query("""
                SELECT e.session_id, s.title, s.starts_at, s.ends_at, e.status
                  FROM session_enrollments e
                  JOIN scheduled_sessions s ON s.tenant_id = e.tenant_id AND s.id = e.session_id
                 WHERE e.tenant_id = ? AND e.customer_id = ?
                   AND s.starts_at >= now()
                   AND e.status IN ('BOOKED', 'WAITLISTED')
                 ORDER BY s.starts_at ASC
                 LIMIT 5
                """, (rs, rowNum) -> new UpcomingSessionItem(
                    rs.getObject("session_id", UUID.class).toString(),
                    rs.getString("title"),
                    toOffsetDateTime(rs, "starts_at"),
                    toOffsetDateTime(rs, "ends_at"),
                    rs.getString("status")
                ), tenantId, customerId);

            List<RecentAttendanceItem> recent = jdbc.query("""
                SELECT e.id, s.title, s.starts_at, e.status, e.checked_in_at
                  FROM session_enrollments e
                  JOIN scheduled_sessions s ON s.tenant_id = e.tenant_id AND s.id = e.session_id
                 WHERE e.tenant_id = ? AND e.customer_id = ?
                 ORDER BY s.starts_at DESC
                 LIMIT 5
                """, (rs, rowNum) -> new RecentAttendanceItem(
                    rs.getObject("id", UUID.class).toString(),
                    rs.getString("title"),
                    toOffsetDateTime(rs, "starts_at"),
                    rs.getString("status"),
                    toOffsetDateTime(rs, "checked_in_at")
                ), tenantId, customerId);

            SectionStatus status = (upcoming.isEmpty() && recent.isEmpty() && (monthlyTarget == null || monthlyTarget == 0))
                ? SectionStatus.EMPTY : SectionStatus.AVAILABLE;

            return new SchedulingSection(
                status,
                monthlyTarget != null ? monthlyTarget : 0,
                attended != null ? attended : 0,
                missed != null ? missed : 0,
                makeupCredits != null ? makeupCredits : 0,
                upcoming,
                recent
            );
        } catch (Exception ex) {
            log.warn("Erro ao carregar agenda do aluno {}", customerId, ex);
            return SchedulingSection.unavailable();
        }
    }

    private TrainingSection buildTrainingSection(UUID tenantId, UUID customerId) {
        try {
            var activePlan = jdbc.query("""
                SELECT id, title, split_code, mesocycle_phase, human_confirmed, confirmed_at, coach_instructions
                  FROM trainer_workout_plans
                 WHERE tenant_id = ? AND customer_id = ? AND status = 'ACTIVE'
                 ORDER BY updated_at DESC LIMIT 1
                """, (rs, rowNum) -> nullableMap(
                    "id", rs.getObject("id", UUID.class).toString(),
                    "title", rs.getString("title"),
                    "splitCode", rs.getString("split_code"),
                    "phase", rs.getString("mesocycle_phase"),
                    "confirmed", rs.getBoolean("human_confirmed"),
                    "confirmedAt", Optional.ofNullable(toOffsetDateTime(rs, "confirmed_at")).orElse(OffsetDateTime.now(ZoneOffset.UTC)),
                    "instructions", Optional.ofNullable(rs.getString("coach_instructions")).orElse("")
                ), tenantId, customerId).stream().findFirst().orElse(null);

            var sessionStats = jdbc.query("""
                SELECT count(*) AS total_count,
                       AVG(rpe) AS avg_rpe,
                       SUM(total_volume_kg) AS total_vol,
                       MAX(performed_at) AS last_performed
                  FROM trainer_session_logs
                 WHERE tenant_id = ? AND customer_id = ?
                """, (rs, rowNum) -> nullableMap(
                    "count", rs.getInt("total_count"),
                    "avgRpe", rs.getDouble("avg_rpe"),
                    "totalVol", rs.getDouble("total_vol"),
                    "lastPerformed", Optional.ofNullable(toOffsetDateTime(rs, "last_performed")).orElse(null)
                ), tenantId, customerId).stream().findFirst().orElse(null);

            int totalCompleted = sessionStats != null && sessionStats.get("count") instanceof Integer cnt ? cnt : 0;
            Double avgRpe = sessionStats != null && sessionStats.get("avgRpe") instanceof Double rpe ? rpe : 0.0;
            Double totalVol = sessionStats != null && sessionStats.get("totalVol") instanceof Double vol ? vol : 0.0;
            OffsetDateTime lastSession = sessionStats != null && sessionStats.get("lastPerformed") instanceof OffsetDateTime dt ? dt : null;

            if (activePlan == null && totalCompleted == 0) {
                return TrainingSection.empty();
            }

            return new TrainingSection(
                SectionStatus.AVAILABLE,
                activePlan != null ? (String) activePlan.get("id") : null,
                activePlan != null ? (String) activePlan.get("title") : null,
                activePlan != null ? (String) activePlan.get("splitCode") : null,
                activePlan != null ? (String) activePlan.get("phase") : null,
                activePlan != null && Boolean.TRUE.equals(activePlan.get("confirmed")),
                activePlan != null ? (OffsetDateTime) activePlan.get("confirmedAt") : null,
                activePlan != null ? (String) activePlan.get("instructions") : null,
                totalCompleted,
                avgRpe != null ? BigDecimal.valueOf(avgRpe).setScale(1, RoundingMode.HALF_UP).doubleValue() : 0.0,
                totalVol != null ? BigDecimal.valueOf(totalVol).setScale(1, RoundingMode.HALF_UP).doubleValue() : 0.0,
                lastSession
            );
        } catch (Exception ex) {
            log.warn("Erro ao carregar treino do aluno {}", customerId, ex);
            return TrainingSection.unavailable();
        }
    }

    private AssessmentsSection buildAssessmentsSection(UUID tenantId, UUID customerId) {
        try {
            var anamnesis = jdbc.query("""
                SELECT main_objective, pain_or_injury_history, health_conditions
                  FROM trainer_anamnesis
                 WHERE tenant_id = ? AND customer_id = ?
                """, (rs, rowNum) -> nullableMap(
                    "objective", Optional.ofNullable(rs.getString("main_objective")).orElse(""),
                    "pain", Optional.ofNullable(rs.getString("pain_or_injury_history")).orElse(""),
                    "conditions", Optional.ofNullable(rs.getString("health_conditions")).orElse("")
                ), tenantId, customerId).stream().findFirst().orElse(null);

            var latestAssessment = jdbc.query("""
                SELECT assessed_at, weight_kg, height_cm, bmi, waist_cm, abdomen_cm, hip_cm
                  FROM trainer_physical_assessments
                 WHERE tenant_id = ? AND customer_id = ?
                 ORDER BY assessed_at DESC, created_at DESC
                 LIMIT 1
                """, (rs, rowNum) -> nullableMap(
                    "date", rs.getDate("assessed_at").toLocalDate(),
                    "weight", rs.getBigDecimal("weight_kg"),
                    "height", Optional.ofNullable(rs.getBigDecimal("height_cm")).orElse(BigDecimal.ZERO),
                    "bmi", Optional.ofNullable(rs.getBigDecimal("bmi")).orElse(BigDecimal.ZERO),
                    "waist", Optional.ofNullable(rs.getBigDecimal("waist_cm")).orElse(BigDecimal.ZERO),
                    "abdomen", Optional.ofNullable(rs.getBigDecimal("abdomen_cm")).orElse(BigDecimal.ZERO),
                    "hip", Optional.ofNullable(rs.getBigDecimal("hip_cm")).orElse(BigDecimal.ZERO)
                ), tenantId, customerId).stream().findFirst().orElse(null);

            BigDecimal previousWeight = jdbc.query("""
                SELECT weight_kg
                  FROM trainer_physical_assessments
                 WHERE tenant_id = ? AND customer_id = ?
                 ORDER BY assessed_at DESC, created_at DESC
                 LIMIT 1 OFFSET 1
                """, rs -> rs.next() ? rs.getBigDecimal("weight_kg") : null, tenantId, customerId);

            BigDecimal currentWeight = latestAssessment != null ? (BigDecimal) latestAssessment.get("weight") : null;
            BigDecimal weightDelta = (currentWeight != null && previousWeight != null)
                ? currentWeight.subtract(previousWeight).setScale(2, RoundingMode.HALF_UP) : null;

            Integer countAssessments = jdbc.query("""
                SELECT count(*) FROM trainer_physical_assessments WHERE tenant_id = ? AND customer_id = ?
                """, rs -> rs.next() ? rs.getInt(1) : 0, tenantId, customerId);

            Integer countCheckins = jdbc.query("""
                SELECT count(*) FROM trainer_wellness_checkins WHERE tenant_id = ? AND customer_id = ?
                """, rs -> rs.next() ? rs.getInt(1) : 0, tenantId, customerId);

            var latestCheckin = jdbc.query("""
                SELECT checked_at, energy_level, pain_reported, pain_notes
                  FROM trainer_wellness_checkins
                 WHERE tenant_id = ? AND customer_id = ?
                 ORDER BY checked_at DESC
                 LIMIT 1
                """, (rs, rowNum) -> nullableMap(
                    "date", rs.getDate("checked_at").toLocalDate(),
                    "energy", rs.getInt("energy_level"),
                    "pain", rs.getBoolean("pain_reported"),
                    "painNotes", Optional.ofNullable(rs.getString("pain_notes")).orElse("")
                ), tenantId, customerId).stream().findFirst().orElse(null);

            if (anamnesis == null && latestAssessment == null && latestCheckin == null) {
                return AssessmentsSection.empty();
            }

            return new AssessmentsSection(
                SectionStatus.AVAILABLE,
                anamnesis != null,
                anamnesis != null ? (String) anamnesis.get("objective") : null,
                anamnesis != null ? (String) anamnesis.get("pain") : null,
                anamnesis != null ? (String) anamnesis.get("conditions") : null,
                latestAssessment != null ? (LocalDate) latestAssessment.get("date") : null,
                currentWeight,
                latestAssessment != null ? (BigDecimal) latestAssessment.get("height") : null,
                latestAssessment != null ? (BigDecimal) latestAssessment.get("bmi") : null,
                weightDelta,
                latestAssessment != null ? (BigDecimal) latestAssessment.get("abdomen") : null,
                latestAssessment != null ? (BigDecimal) latestAssessment.get("waist") : null,
                latestAssessment != null ? (BigDecimal) latestAssessment.get("hip") : null,
                countAssessments != null ? countAssessments : 0,
                countCheckins != null ? countCheckins : 0,
                latestCheckin != null ? (LocalDate) latestCheckin.get("date") : null,
                latestCheckin != null ? (Integer) latestCheckin.get("energy") : null,
                latestCheckin != null ? (Boolean) latestCheckin.get("pain") : false,
                latestCheckin != null ? (String) latestCheckin.get("painNotes") : null
            );
        } catch (Exception ex) {
            log.warn("Erro ao carregar avaliações do aluno {}", customerId, ex);
            return AssessmentsSection.unavailable();
        }
    }

    private NutritionSection buildNutritionSection(UUID tenantId, UUID customerId) {
        try {
            var profile = jdbc.query("""
                SELECT objective, meal_routine, food_preferences_json, avoided_foods_json,
                       allergies_json, intolerances_json, restrictions_json
                  FROM trainer_nutrition_profiles
                 WHERE tenant_id = ? AND customer_id = ?
                """, (rs, rowNum) -> nullableMap(
                    "objective", Optional.ofNullable(rs.getString("objective")).orElse(""),
                    "routine", Optional.ofNullable(rs.getString("meal_routine")).orElse(""),
                    "prefs", parseStringList(rs.getString("food_preferences_json")),
                    "avoided", parseStringList(rs.getString("avoided_foods_json")),
                    "allergies", parseStringList(rs.getString("allergies_json")),
                    "intolerances", parseStringList(rs.getString("intolerances_json")),
                    "restrictions", parseStringList(rs.getString("restrictions_json"))
                ), tenantId, customerId).stream().findFirst().orElse(null);

            var plan = jdbc.query("""
                SELECT id, title, status, nutritionist_name, nutritionist_crn, nutritionist_validated_at
                  FROM trainer_nutrition_plans
                 WHERE tenant_id = ? AND customer_id = ?
                 ORDER BY (CASE WHEN status = 'APPROVED' THEN 0 WHEN status = 'PENDING_REVIEW' THEN 1 ELSE 2 END), updated_at DESC
                 LIMIT 1
                """, (rs, rowNum) -> nullableMap(
                    "id", rs.getObject("id", UUID.class).toString(),
                    "title", rs.getString("title"),
                    "status", rs.getString("status"),
                    "nutriName", Optional.ofNullable(rs.getString("nutritionist_name")).orElse(""),
                    "crn", Optional.ofNullable(rs.getString("nutritionist_crn")).orElse(""),
                    "validatedAt", Optional.ofNullable(toOffsetDateTime(rs, "nutritionist_validated_at")).orElse(null)
                ), tenantId, customerId).stream().findFirst().orElse(null);

            if (profile == null && plan == null) {
                return NutritionSection.empty();
            }

            @SuppressWarnings("unchecked")
            List<String> prefs = profile != null ? (List<String>) profile.get("prefs") : List.of();
            @SuppressWarnings("unchecked")
            List<String> avoided = profile != null ? (List<String>) profile.get("avoided") : List.of();
            @SuppressWarnings("unchecked")
            List<String> allergies = profile != null ? (List<String>) profile.get("allergies") : List.of();
            @SuppressWarnings("unchecked")
            List<String> intolerances = profile != null ? (List<String>) profile.get("intolerances") : List.of();
            @SuppressWarnings("unchecked")
            List<String> restrictions = profile != null ? (List<String>) profile.get("restrictions") : List.of();

            boolean isValidated = plan != null && "APPROVED".equalsIgnoreCase((String) plan.get("status"))
                && plan.get("crn") instanceof String crn && !crn.isBlank();

            return new NutritionSection(
                SectionStatus.AVAILABLE,
                profile != null,
                profile != null ? (String) profile.get("objective") : null,
                profile != null ? (String) profile.get("routine") : null,
                prefs,
                avoided,
                allergies,
                intolerances,
                restrictions,
                plan != null ? (String) plan.get("id") : null,
                plan != null ? (String) plan.get("title") : null,
                plan != null ? (String) plan.get("status") : null,
                isValidated,
                plan != null ? (String) plan.get("nutriName") : null,
                plan != null ? (String) plan.get("crn") : null,
                plan != null && plan.get("validatedAt") instanceof OffsetDateTime vdt ? vdt : null
            );
        } catch (Exception ex) {
            log.warn("Erro ao carregar nutrição do aluno {}", customerId, ex);
            return NutritionSection.unavailable();
        }
    }

    private FinanceSection buildFinanceSection(UUID tenantId, UUID customerId) {
        try {
            var contract = jdbc.query("""
                SELECT id, status, price_amount, currency, billing_interval, starts_at, ends_at
                  FROM membership_contracts
                 WHERE tenant_id = ? AND customer_id = ?
                 ORDER BY (CASE WHEN status = 'ACTIVE' THEN 0 ELSE 1 END), created_at DESC
                 LIMIT 1
                """, (rs, rowNum) -> nullableMap(
                    "id", rs.getObject("id", UUID.class).toString(),
                    "status", rs.getString("status"),
                    "price", rs.getBigDecimal("price_amount"),
                    "currency", rs.getString("currency"),
                    "interval", rs.getString("billing_interval"),
                    "startsAt", rs.getDate("starts_at").toLocalDate(),
                    "endsAt", Optional.ofNullable(rs.getDate("ends_at")).map(java.sql.Date::toLocalDate).orElse(null)
                ), tenantId, customerId).stream().findFirst().orElse(null);

            var docs = jdbc.query("""
                SELECT COUNT(*) AS open_count,
                       COALESCE(SUM(GREATEST(d.total_amount - COALESCE(s.settled_amount, 0), 0)), 0) AS total_outstanding,
                       MIN(d.due_date) AS earliest_due
                  FROM finance_documents d
                  LEFT JOIN LATERAL (
                      SELECT SUM(settlement.amount) AS settled_amount
                        FROM finance_document_settlements settlement
                       WHERE settlement.tenant_id = d.tenant_id
                         AND settlement.document_id = d.id
                  ) s ON TRUE
                 WHERE d.tenant_id = ? AND d.customer_id = ?
                   AND d.kind = 'RECEIVABLE'
                   AND d.status IN ('OPEN', 'PARTIALLY_SETTLED')
                   AND GREATEST(d.total_amount - COALESCE(s.settled_amount, 0), 0) > 0
                """, (rs, rowNum) -> nullableMap(
                    "count", rs.getInt("open_count"),
                    "total", rs.getBigDecimal("total_outstanding"),
                    "due", Optional.ofNullable(rs.getDate("earliest_due")).map(java.sql.Date::toLocalDate).orElse(null)
                ), tenantId, customerId).stream().findFirst().orElse(null);

            int openCount = docs != null && docs.get("count") instanceof Integer cnt ? cnt : 0;
            BigDecimal outstanding = docs != null && docs.get("total") instanceof BigDecimal tot ? tot : BigDecimal.ZERO;
            LocalDate nextDue = docs != null && docs.get("due") instanceof LocalDate ld ? ld : null;

            String standing;
            if (contract == null) {
                standing = "NO_CONTRACT";
            } else if (openCount == 0) {
                standing = "UP_TO_DATE";
            } else if (nextDue != null && nextDue.isBefore(LocalDate.now())) {
                standing = "OVERDUE";
            } else {
                standing = "PENDING";
            }

            return new FinanceSection(
                SectionStatus.AVAILABLE,
                standing,
                contract != null ? (String) contract.get("id") : null,
                contract != null ? (String) contract.get("status") : "NONE",
                contract != null ? (BigDecimal) contract.get("price") : BigDecimal.ZERO,
                contract != null ? (String) contract.get("currency") : "BRL",
                contract != null ? (String) contract.get("interval") : "MONTHLY",
                contract != null ? (LocalDate) contract.get("startsAt") : null,
                contract != null && contract.get("endsAt") instanceof LocalDate ed ? ed : null,
                openCount,
                outstanding,
                nextDue
            );
        } catch (Exception ex) {
            log.warn("Erro ao carregar dados financeiros do aluno {}", customerId, ex);
            return FinanceSection.unavailable();
        }
    }

    private CommunicationSection buildCommunicationSection(UUID tenantId, UUID customerId) {
        try {
            var conv = jdbc.query("""
                SELECT id, contact_phone, unread_count, last_message_text, last_message_at
                  FROM whatsapp_conversations
                 WHERE tenant_id = ? AND customer_id = ?
                 ORDER BY last_message_at DESC
                 LIMIT 1
                """, (rs, rowNum) -> nullableMap(
                    "id", rs.getObject("id", UUID.class).toString(),
                    "phone", rs.getString("contact_phone"),
                    "unread", rs.getInt("unread_count"),
                    "lastText", Optional.ofNullable(rs.getString("last_message_text")).orElse(""),
                    "lastAt", toOffsetDateTime(rs, "last_message_at")
                ), tenantId, customerId).stream().findFirst().orElse(null);

            Integer pendingOutbox = jdbc.query("""
                SELECT count(*) FROM whatsapp_outbox
                 WHERE tenant_id = ? AND customer_id = ? AND status = 'PENDING'
                """, rs -> rs.next() ? rs.getInt(1) : 0, tenantId, customerId);

            Boolean instanceConfigured = jdbc.query("""
                SELECT count(*) > 0 FROM whatsapp_instances WHERE tenant_id = ?
                """, rs -> rs.next() && rs.getBoolean(1), tenantId);

            if (conv == null && (pendingOutbox == null || pendingOutbox == 0)) {
                return new CommunicationSection(
                    SectionStatus.EMPTY,
                    Boolean.TRUE.equals(instanceConfigured),
                    null, null, 0, null, null, 0
                );
            }

            return new CommunicationSection(
                SectionStatus.AVAILABLE,
                Boolean.TRUE.equals(instanceConfigured),
                conv != null ? (String) conv.get("id") : null,
                conv != null ? (String) conv.get("phone") : null,
                conv != null && conv.get("unread") instanceof Integer unread ? unread : 0,
                conv != null ? (String) conv.get("lastText") : null,
                conv != null ? (OffsetDateTime) conv.get("lastAt") : null,
                pendingOutbox != null ? pendingOutbox : 0
            );
        } catch (Exception ex) {
            log.warn("Erro ao carregar comunicação do aluno {}", customerId, ex);
            return CommunicationSection.unavailable();
        }
    }

    private AiSection buildAiSection(
        UUID tenantId,
        UUID customerId,
        AssessmentsSection assessments,
        SchedulingSection scheduling
    ) {
        try {
            var rec = jdbc.query("""
                SELECT id, problem_opportunity, suggestion, rationale, expected_benefit, confidence_level, created_at
                  FROM trainer_ai_recommendations
                 WHERE tenant_id = ? AND customer_id = ?
                 ORDER BY (CASE WHEN status = 'PENDING' THEN 0 ELSE 1 END), created_at DESC
                 LIMIT 1
                """, (rs, rowNum) -> nullableMap(
                    "id", rs.getObject("id", UUID.class).toString(),
                    "problem", rs.getString("problem_opportunity"),
                    "suggestion", rs.getString("suggestion"),
                    "rationale", rs.getString("rationale"),
                    "benefit", rs.getString("expected_benefit"),
                    "confidence", rs.getString("confidence_level"),
                    "createdAt", toOffsetDateTime(rs, "created_at")
                ), tenantId, customerId).stream().findFirst().orElse(null);

            Integer pendingCount = jdbc.query("""
                SELECT count(*) FROM trainer_ai_recommendations
                 WHERE tenant_id = ? AND customer_id = ? AND status = 'PENDING'
                """, rs -> rs.next() ? rs.getInt(1) : 0, tenantId, customerId);

            List<String> tags = new ArrayList<>();
            String priority = "NORMAL";

            if (Boolean.TRUE.equals(assessments.painReportedInLastCheckin())) {
                tags.add("DOR_RELATADA");
                priority = "URGENT";
            }
            if (scheduling.missedThisMonth() >= 3) {
                tags.add("QUEDA_FREQUENCIA");
                if (!"URGENT".equals(priority)) priority = "HIGH";
            }
            if (assessments.weightDeltaKg() != null && assessments.weightDeltaKg().abs().compareTo(BigDecimal.valueOf(3)) > 0) {
                tags.add("DELTA_PESO_SIGNIFICATIVO");
                if ("NORMAL".equals(priority)) priority = "MEDIUM";
            }
            if (tags.isEmpty()) {
                tags.add("EVOLUCAO_ESTAVEL");
            }

            return new AiSection(
                SectionStatus.AVAILABLE,
                priority,
                tags,
                pendingCount != null ? pendingCount : 0,
                rec != null ? (String) rec.get("id") : null,
                rec != null ? (String) rec.get("problem") : null,
                rec != null ? (String) rec.get("suggestion") : null,
                rec != null ? (String) rec.get("rationale") : null,
                rec != null ? (String) rec.get("benefit") : null,
                rec != null ? (String) rec.get("confidence") : "MEDIUM",
                rec != null ? (OffsetDateTime) rec.get("createdAt") : null
            );
        } catch (Exception ex) {
            log.warn("Erro ao carregar IA do aluno {}", customerId, ex);
            return AiSection.unavailable();
        }
    }

    private List<TimelineItem> buildTimeline(UUID tenantId, UUID customerId) {
        List<TimelineItem> events = new ArrayList<>();
        try {
            // 1. Presenças recentes
            events.addAll(jdbc.query("""
                SELECT e.id, s.title, s.starts_at, e.status
                  FROM session_enrollments e
                  JOIN scheduled_sessions s ON s.tenant_id = e.tenant_id AND s.id = e.session_id
                 WHERE e.tenant_id = ? AND e.customer_id = ?
                 ORDER BY s.starts_at DESC
                 LIMIT 5
                """, (rs, rowNum) -> new TimelineItem(
                    rs.getObject("id", UUID.class).toString(),
                    "AGENDA",
                    "Aula: " + rs.getString("title"),
                    "Status: " + rs.getString("status"),
                    toOffsetDateTime(rs, "starts_at"),
                    "ATTENDED".equalsIgnoreCase(rs.getString("status")) ? "success" : "neutral",
                    "{}"
                ), tenantId, customerId));

            // 2. Avaliações físicas
            events.addAll(jdbc.query("""
                SELECT id, assessed_at, weight_kg, created_at
                  FROM trainer_physical_assessments
                 WHERE tenant_id = ? AND customer_id = ?
                 ORDER BY assessed_at DESC
                 LIMIT 5
                """, (rs, rowNum) -> new TimelineItem(
                    rs.getObject("id", UUID.class).toString(),
                    "AVALIACAO",
                    "Avaliação Física Realizada",
                    "Peso registrado: " + rs.getBigDecimal("weight_kg") + " kg",
                    toOffsetDateTime(rs, "created_at"),
                    "info",
                    "{}"
                ), tenantId, customerId));

            // 3. Check-ins de bem-estar
            events.addAll(jdbc.query("""
                SELECT id, checked_at, energy_level, pain_reported, created_at
                  FROM trainer_wellness_checkins
                 WHERE tenant_id = ? AND customer_id = ?
                 ORDER BY checked_at DESC
                 LIMIT 5
                """, (rs, rowNum) -> new TimelineItem(
                    rs.getObject("id", UUID.class).toString(),
                    "CHECKIN",
                    "Check-in Quinzenal Concluído",
                    "Disposição: nível " + rs.getInt("energy_level") + "/5" + (rs.getBoolean("pain_reported") ? " (Dor relatada)" : ""),
                    toOffsetDateTime(rs, "created_at"),
                    rs.getBoolean("pain_reported") ? "warning" : "success",
                    "{}"
                ), tenantId, customerId));

            // 4. Sessões de treino executadas
            events.addAll(jdbc.query("""
                SELECT id, performed_at, duration_minutes, total_volume_kg
                  FROM trainer_session_logs
                 WHERE tenant_id = ? AND customer_id = ?
                 ORDER BY performed_at DESC
                 LIMIT 5
                """, (rs, rowNum) -> new TimelineItem(
                    rs.getObject("id", UUID.class).toString(),
                    "TREINO",
                    "Sessão de Treino Concluída",
                    "Duração: " + rs.getInt("duration_minutes") + " min | Volume: " + rs.getBigDecimal("total_volume_kg") + " kg",
                    toOffsetDateTime(rs, "performed_at"),
                    "brand",
                    "{}"
                ), tenantId, customerId));

            // 5. Decisões de IA
            events.addAll(jdbc.query("""
                SELECT id, status, problem_opportunity, created_at, decided_at
                  FROM trainer_ai_recommendations
                 WHERE tenant_id = ? AND customer_id = ?
                 ORDER BY created_at DESC
                 LIMIT 5
                """, (rs, rowNum) -> {
                    OffsetDateTime dt = rs.getTimestamp("decided_at") != null
                        ? toOffsetDateTime(rs, "decided_at") : toOffsetDateTime(rs, "created_at");
                    return new TimelineItem(
                        rs.getObject("id", UUID.class).toString(),
                        "IA",
                        "Recomendação KOVIAN IA: " + rs.getString("status"),
                        rs.getString("problem_opportunity"),
                        dt,
                        "purple",
                        "{}"
                    );
                }, tenantId, customerId));

            // Ordena cronologicamente decrescente
            events.sort(Comparator.comparing(TimelineItem::occurredAt, Comparator.nullsLast(Comparator.reverseOrder())));
            if (events.size() > 15) {
                events = events.subList(0, 15);
            }
        } catch (Exception ex) {
            log.warn("Erro ao compilar timeline do aluno {}", customerId, ex);
        }
        return events;
    }

    /**
     * Builds an insertion-ordered map that supports nullable database columns.
     * Map.of rejects null values, which is unsuitable for optional Student 360 fields.
     */
    public static Map<String, Object> nullableMap(Object... entries) {
        if (entries == null || entries.length % 2 != 0) {
            throw new IllegalArgumentException("Map entries must be non-null key/value pairs.");
        }

        Map<String, Object> values = new LinkedHashMap<>(entries.length / 2);
        for (int index = 0; index < entries.length; index += 2) {
            if (!(entries[index] instanceof String key) || key.isBlank()) {
                throw new IllegalArgumentException("Map keys must be non-blank strings.");
            }
            values.put(key, entries[index + 1]);
        }
        return values;
    }

    private List<String> parseStringList(String json) {
        if (json == null || json.isBlank() || "[]".equals(json.trim())) return List.of();
        try {
            return objectMapper.readValue(json, STRING_LIST_REF);
        } catch (Exception ex) {
            return List.of();
        }
    }

    private static OffsetDateTime toOffsetDateTime(ResultSet rs, String column) throws SQLException {
        var ts = rs.getTimestamp(column);
        if (ts == null) return null;
        return ts.toInstant().atOffset(ZoneOffset.UTC);
    }
}
