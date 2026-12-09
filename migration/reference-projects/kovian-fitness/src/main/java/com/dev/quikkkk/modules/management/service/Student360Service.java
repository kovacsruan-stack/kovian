package com.dev.quikkkk.modules.management.service;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.modules.management.entity.ClassEnrollment;
import com.dev.quikkkk.modules.management.entity.Contract;
import com.dev.quikkkk.modules.management.repository.IClassEnrollmentRepository;
import com.dev.quikkkk.modules.management.repository.IContractRepository;
import com.dev.quikkkk.modules.membership.entity.Membership;
import com.dev.quikkkk.modules.membership.entity.Payment;
import com.dev.quikkkk.modules.membership.enums.MembershipStatus;
import com.dev.quikkkk.modules.membership.repository.IMembershipRepository;
import com.dev.quikkkk.modules.membership.repository.IPaymentRepository;
import com.dev.quikkkk.modules.nutrition.entity.MealPlan;
import com.dev.quikkkk.modules.nutrition.repository.IMealPlanRepository;
import com.dev.quikkkk.modules.progress.entity.BodyMeasurement;
import com.dev.quikkkk.modules.progress.entity.Goal;
import com.dev.quikkkk.modules.progress.repository.IBodyMeasurementRepository;
import com.dev.quikkkk.modules.progress.repository.IGoalRepository;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import com.dev.quikkkk.modules.user.repository.IClientProfileRepository;
import com.dev.quikkkk.modules.workout.entity.ClientWorkoutPlan;
import com.dev.quikkkk.modules.workout.repository.IAttendanceRepository;
import com.dev.quikkkk.modules.workout.repository.IClientWorkoutPlanRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.dev.quikkkk.core.enums.ErrorCode.CLIENT_PROFILE_NOT_FOUND;

@Service
@RequiredArgsConstructor
public class Student360Service {

    private static final int MAX_MEMBERSHIPS = 12;
    private static final int MAX_PAYMENTS = 30;
    private static final int MAX_WORKOUTS = 8;
    private static final int MAX_NUTRITION_PLANS = 5;
    private static final int MAX_MEASUREMENTS = 12;
    private static final int MAX_GOALS = 10;

    private final IClientProfileRepository clientRepository;
    private final IMembershipRepository membershipRepository;
    private final IPaymentRepository paymentRepository;
    private final IContractRepository contractRepository;
    private final IClientWorkoutPlanRepository workoutPlanRepository;
    private final IMealPlanRepository mealPlanRepository;
    private final IBodyMeasurementRepository measurementRepository;
    private final IGoalRepository goalRepository;
    private final IClassEnrollmentRepository enrollmentRepository;
    private final IAttendanceRepository attendanceRepository;

    @Transactional(readOnly = true)
    public Student360Response getStudent360(String clientId) {
        ClientProfile client = getClient(clientId);
        return buildStudent360(client);
    }

    @Transactional(readOnly = true)
    public List<Student360TimelineEvent> getTimeline(String clientId, int limit) {
        ClientProfile client = getClient(clientId);
        int safeLimit = Math.max(1, Math.min(limit, 100));
        Student360Response data = buildStudent360(client);

        List<Student360TimelineEvent> events = new java.util.ArrayList<>();

        data.membershipHistory().forEach(item ->
            events.add(event("MEMBERSHIP", "Membership " + item.status(), item.startDate(),
                    item.id(), item.status(), "membership")));

        data.payments().forEach(item ->
            events.add(event("PAYMENT", item.description() == null ? "Pagamento" : item.description(),
                    item.paymentDate(), item.id(), item.status(), "payment")));

        data.contracts().forEach(item ->
            events.add(event("CONTRACT", item.title(), item.acceptedAt(),
                    item.id(), item.acceptedAt() == null ? "PENDING" : "ACCEPTED", "contract")));

        data.workouts().forEach(item ->
            events.add(event("WORKOUT", item.planName(), item.assignedDate(),
                    item.id(), item.status(), "workout")));

        data.nutritionPlans().forEach(item ->
            events.add(event("NUTRITION", "Plano alimentar", item.planDate() == null
                            ? null : item.planDate().atStartOfDay(),
                    item.id(), "ACTIVE", "nutrition")));

        data.measurementHistory().forEach(item ->
            events.add(event("ASSESSMENT", "AvaliaÃƒÂ§ÃƒÂ£o fÃƒÂ­sica", item.measurementDate(),
                    item.id(), "RECORDED", "assessment")));

        data.goals().forEach(item ->
            events.add(event("GOAL", item.title(), item.startDate(),
                    item.id(), item.status(), "goal")));

        data.classes().forEach(item ->
            events.add(event("CLASS", item.name(),
                    item.startDate() == null ? null : item.startDate().atStartOfDay(),
                    item.id(), "ENROLLED", "class")));

        if (data.lastVisit() != null) {
            events.add(event("ATTENDANCE", "ÃƒÅ¡ltima presenÃƒÂ§a", data.lastVisit(),
                    clientId, "PRESENT", "attendance"));
        }

        return events.stream()
                .filter(item -> item.date() != null)
                .sorted(java.util.Comparator.comparing(Student360TimelineEvent::date).reversed()
                        .thenComparing(Student360TimelineEvent::id, java.util.Comparator.reverseOrder()))
                .limit(safeLimit)
                .toList();
    }

    private Student360TimelineEvent event(String type, String title, LocalDateTime date,
                                          String referenceId, String status, String source) {
        return new Student360TimelineEvent(
                type + ":" + (referenceId == null ? "unknown" : referenceId),
                type,
                title,
                date,
                referenceId,
                status,
                source
        );
    }

    public record Student360TimelineEvent(
            String id,
            String type,
            String title,
            LocalDateTime date,
            String referenceId,
            String status,
            String source
    ) {}

    @Transactional(readOnly = true)
    public byte[] exportStudent360(String clientId) {
        ClientProfile client = getClient(clientId);
        Student360Response data = buildStudent360(client);

        StringBuilder csv = new StringBuilder(8192);
        csv.append("secao;campo;valor\n");

        row(csv, "perfil", "id", data.profile().id());
        row(csv, "perfil", "nome", data.profile().firstname() + " " + data.profile().lastname());
        row(csv, "perfil", "email", data.profile().email());
        row(csv, "perfil", "telefone", data.profile().phone());
        row(csv, "perfil", "nascimento", data.profile().birthdate());
        row(csv, "perfil", "altura_cm", data.profile().height());
        row(csv, "perfil", "peso_kg", data.profile().weight());
        row(csv, "perfil", "genero", data.profile().gender());
        row(csv, "perfil", "ativo", data.profile().active());

        row(csv, "resumo", "total_visitas", data.totalVisits());
        row(csv, "resumo", "ultima_presenca", data.lastVisit());
        row(csv, "resumo", "pagamentos_pendentes", data.pendingPaymentsCount());

        if (data.activeMembership() != null) {
            row(csv, "mensalidade_ativa", "id", data.activeMembership().id());
            row(csv, "mensalidade_ativa", "tipo", data.activeMembership().type());
            row(csv, "mensalidade_ativa", "status", data.activeMembership().status());
            row(csv, "mensalidade_ativa", "inicio", data.activeMembership().startDate());
            row(csv, "mensalidade_ativa", "fim", data.activeMembership().endDate());
            row(csv, "mensalidade_ativa", "visitas_restantes", data.activeMembership().visitsLeft());
        }

        data.membershipHistory().forEach(m -> {
            row(csv, "historico_mensalidades", "id", m.id());
            row(csv, "historico_mensalidades", "tipo", m.type());
            row(csv, "historico_mensalidades", "status", m.status());
            row(csv, "historico_mensalidades", "inicio", m.startDate());
            row(csv, "historico_mensalidades", "fim", m.endDate());
            row(csv, "historico_mensalidades", "visitas_restantes", m.visitsLeft());
        });

        data.payments().forEach(p -> {
            row(csv, "pagamentos", "id", p.id());
            row(csv, "pagamentos", "valor", p.amount());
            row(csv, "pagamentos", "moeda", p.currency());
            row(csv, "pagamentos", "status", p.status());
            row(csv, "pagamentos", "metodo", p.method());
            row(csv, "pagamentos", "data_pagamento", p.paymentDate());
            row(csv, "pagamentos", "vencimento", p.dueDate());
            row(csv, "pagamentos", "data_pagamento_confirmado", p.paidAt());
            row(csv, "pagamentos", "descricao", p.description());
        });

        data.contracts().forEach(c -> {
            row(csv, "contratos", "id", c.id());
            row(csv, "contratos", "titulo", c.title());
            row(csv, "contratos", "versao", c.version());
            row(csv, "contratos", "ativo", c.active());
            row(csv, "contratos", "aceito_em", c.acceptedAt());
            row(csv, "contratos", "aceito_por", c.acceptedByUserId());
        });

        data.workouts().forEach(w -> {
            row(csv, "treinos", "id", w.id());
            row(csv, "treinos", "plano_id", w.planId());
            row(csv, "treinos", "plano", w.planName());
            row(csv, "treinos", "status", w.status());
            row(csv, "treinos", "atribuido_em", w.assignedDate());
            row(csv, "treinos", "inicio", w.startDate());
            row(csv, "treinos", "fim", w.endDate());
            row(csv, "treinos", "conclusao_percentual", w.completionPercentage());
        });

        data.nutritionPlans().forEach(n -> {
            row(csv, "nutricao", "id", n.id());
            row(csv, "nutricao", "data", n.planDate());
            row(csv, "nutricao", "calorias_totais", n.totalCalories());
            row(csv, "nutricao", "calorias_alvo", n.targetCalories());
            row(csv, "nutricao", "observacoes", n.notes());
        });

        data.measurementHistory().forEach(m -> {
            row(csv, "medidas", "id", m.id());
            row(csv, "medidas", "data", m.measurementDate());
            row(csv, "medidas", "peso", m.weight());
            row(csv, "medidas", "gordura_percentual", m.bodyFatPercentage());
            row(csv, "medidas", "massa_muscular", m.muscleMass());
            row(csv, "medidas", "imc", m.bmi());
            row(csv, "medidas", "bmr", m.bmr());
            row(csv, "medidas", "agua_corporal_percentual", m.bodyWaterPercentage());
        });

        data.goals().forEach(g -> {
            row(csv, "metas", "id", g.id());
            row(csv, "metas", "titulo", g.title());
            row(csv, "metas", "tipo", g.type());
            row(csv, "metas", "status", g.status());
            row(csv, "metas", "valor_inicial", g.startValue());
            row(csv, "metas", "valor_atual", g.currentValue());
            row(csv, "metas", "valor_alvo", g.targetValue());
            row(csv, "metas", "unidade", g.unit());
            row(csv, "metas", "progresso_percentual", g.progressPercentage());
            row(csv, "metas", "inicio", g.startDate());
            row(csv, "metas", "alvo", g.targetDate());
            row(csv, "metas", "conclusao", g.completionDate());
        });

        data.classes().forEach(c -> {
            row(csv, "turmas", "id", c.id());
            row(csv, "turmas", "nome", c.name());
            row(csv, "turmas", "dia_semana", c.dayOfWeek());
            row(csv, "turmas", "horario", c.startTime());
            row(csv, "turmas", "inicio", c.startDate());
            row(csv, "turmas", "fim", c.endDate());
        });

        return ("\uFEFF" + csv).getBytes(StandardCharsets.UTF_8);
    }

    private Student360Response buildStudent360(ClientProfile client) {
        String clientId = client.getId();

        List<Membership> memberships = membershipRepository.findAllByClientIdOrderByCreatedDateDesc(clientId);
        Membership activeMembership = membershipRepository
                .findMembershipByClientIdAndStatus(clientId, MembershipStatus.ACTIVE)
                .orElse(null);

        List<Payment> payments = paymentRepository
                .findPaymentsByClientId(clientId, PageRequest.of(0, MAX_PAYMENTS, Sort.by(Sort.Direction.DESC, "paymentDate").and(Sort.by(Sort.Direction.DESC, "id"))))
                .getContent();

        List<Contract> contracts = contractRepository.findAllByClientIdOrderByCreatedDateDesc(clientId);
        List<ClientWorkoutPlan> workoutPlans = workoutPlanRepository.findByClientId(clientId).stream()
                .sorted((a, b) -> {
                    LocalDateTime ad = a.getAssignedDate();
                    LocalDateTime bd = b.getAssignedDate();
                    if (ad == null && bd == null) return b.getId().compareTo(a.getId());
                    if (ad == null) return 1;
                    if (bd == null) return -1;
                    int result = bd.compareTo(ad);
                    return result != 0 ? result : b.getId().compareTo(a.getId());
                })
                .limit(MAX_WORKOUTS)
                .toList();

        List<MealPlan> mealPlans = mealPlanRepository
                .findByClientIdOrderByPlanDateDesc(clientId, PageRequest.of(0, MAX_NUTRITION_PLANS))
                .getContent();

        List<BodyMeasurement> measurements = measurementRepository.findAllBodyMeasurementsByClientId(clientId).stream()
                .sorted((a, b) -> {
                    int result = b.getMeasurementDate().compareTo(a.getMeasurementDate());
                    return result != 0 ? result : b.getId().compareTo(a.getId());
                })
                .limit(MAX_MEASUREMENTS)
                .toList();

        List<Goal> goals = goalRepository
                .findAllByClientId(clientId, PageRequest.of(0, MAX_GOALS, Sort.by(Sort.Direction.DESC, "createdDate").and(Sort.by(Sort.Direction.DESC, "id"))))
                .getContent();

        List<ClassEnrollment> enrollments = enrollmentRepository
                .findAllByClientIdAndStatusOrderByCreatedDateDesc(clientId, "ACTIVE");

        long visits = attendanceRepository.countTotalVisitsByClient(clientId);
        LocalDateTime lastVisit = attendanceRepository.findLastVisitByClient(clientId);

        StudentProfile profile = new StudentProfile(
                client.getId(),
                client.getFirstname(),
                client.getLastname(),
                client.getUser().getEmail(),
                client.getPhone(),
                client.getBirthdate(),
                client.getHeight(),
                client.getWeight(),
                client.getGender() == null ? null : client.getGender().name(),
                client.isActive()
        );

        Map<String, BigDecimal> pendingByCurrency = sumPaymentsByCurrency(payments, "PENDING");
        Map<String, BigDecimal> paidByCurrency = sumPaymentsByCurrency(payments, "PAID");

        return new Student360Response(
                profile,
                activeMembership == null ? null : toMembership(activeMembership),
                memberships.stream().limit(MAX_MEMBERSHIPS).map(this::toMembership).toList(),
                payments.stream().map(this::toPayment).toList(),
                pendingByCurrency,
                paidByCurrency,
                payments.stream().filter(p -> "PENDING".equals(p.getStatus().name())).count(),
                contracts.stream().limit(MAX_MEMBERSHIPS).map(this::toContract).toList(),
                workoutPlans.stream().map(this::toWorkout).toList(),
                mealPlans.stream().map(this::toMealPlan).toList(),
                measurements.stream().map(this::toMeasurement).toList(),
                measurements.isEmpty() ? null : toMeasurement(measurements.get(0)),
                goals.stream().map(this::toGoal).toList(),
                visits,
                lastVisit,
                enrollments.stream().map(item -> new ClassSummary(
                        item.getTrainingClass().getId(),
                        item.getTrainingClass().getName(),
                        item.getTrainingClass().getDayOfWeek().name(),
                        item.getTrainingClass().getStartTime().toString(),
                        item.getStartDate(),
                        item.getEndDate()
                )).toList()
        );
    }

    private ClientProfile getClient(String clientId) {
        if (clientId == null || clientId.isBlank()) {
            throw new BusinessException(CLIENT_PROFILE_NOT_FOUND);
        }
        return clientRepository.findWithUserById(clientId)
                .orElseThrow(() -> new BusinessException(CLIENT_PROFILE_NOT_FOUND));
    }

    private Map<String, BigDecimal> sumPaymentsByCurrency(List<Payment> payments, String status) {
        return payments.stream()
                .filter(p -> status.equals(p.getStatus().name()))
                .collect(Collectors.groupingBy(
                        p -> p.getCurrency().name(),
                        LinkedHashMap::new,
                        Collectors.reducing(BigDecimal.ZERO, Payment::getAmount, BigDecimal::add)
                ));
    }

    private void row(StringBuilder csv, String section, String field, Object value) {
        csv.append(csvCell(section))
                .append(';')
                .append(csvCell(field))
                .append(';')
                .append(csvCell(value == null ? "" : String.valueOf(value)))
                .append('\n');
    }

    private String csvCell(String value) {
        String safe = value == null ? "" : value.replace("\"", "\"\"");
        if (!safe.isEmpty() && "=+-@".indexOf(safe.charAt(0)) >= 0) {
            safe = "'" + safe;
        }
        return "\"" + safe + "\"";
    }

    private MembershipSummary toMembership(Membership m) {
        return new MembershipSummary(m.getId(), m.getType().name(), m.getStatus().name(), m.getStartDate(), m.getEndDate(), m.getVisitsLeft(), m.getDurationMonths());
    }

    private PaymentSummary toPayment(Payment p) {
        return new PaymentSummary(p.getId(), p.getAmount(), p.getCurrency().name(), p.getStatus().name(), p.getMethod().name(), p.getPaymentDate(), p.getDueDate(), p.getPaidAt(), p.getDescription(), p.getMembership() == null ? null : p.getMembership().getId());
    }

    private ContractSummary toContract(Contract c) {
        return new ContractSummary(c.getId(), c.getTitle(), c.getVersion(), c.isActive(), c.getMembership() == null ? null : c.getMembership().getId(), c.getAcceptedAt(), c.getAcceptedByUserId());
    }

    private WorkoutSummary toWorkout(ClientWorkoutPlan a) {
        return new WorkoutSummary(a.getId(), a.getWorkoutPlan().getId(), a.getWorkoutPlan().getName(), a.getStatus().name(), a.getAssignedDate(), a.getStartDate(), a.getEndDate(), a.getCompletionPercentage());
    }

    private MealPlanSummary toMealPlan(MealPlan p) {
        return new MealPlanSummary(p.getId(), p.getPlanDate(), p.getTotalCalories(), p.getTargetCalories(), p.getNotes());
    }

    private MeasurementSummary toMeasurement(BodyMeasurement m) {
        return new MeasurementSummary(m.getId(), m.getMeasurementDate(), m.getWeight(), m.getBodyFatPercentage(), m.getMuscleMass(), m.getBmi(), m.getBmr(), m.getBodyWaterPercentage());
    }

    private GoalSummary toGoal(Goal g) {
        return new GoalSummary(g.getId(), g.getTitle(), g.getGoalType().name(), g.getStatus().name(), g.getStartValue(), g.getCurrentValue(), g.getTargetValue(), g.getUnit() == null ? null : g.getUnit().name(), g.getProgressPercentage(), g.getStartDate(), g.getTargetDate(), g.getCompletionDate());
    }

    public record Student360Response(
            StudentProfile profile,
            MembershipSummary activeMembership,
            List<MembershipSummary> membershipHistory,
            List<PaymentSummary> payments,
            Map<String, BigDecimal> pendingByCurrency,
            Map<String, BigDecimal> paidByCurrency,
            long pendingPaymentsCount,
            List<ContractSummary> contracts,
            List<WorkoutSummary> workouts,
            List<MealPlanSummary> nutritionPlans,
            List<MeasurementSummary> measurementHistory,
            MeasurementSummary latestAssessment,
            List<GoalSummary> goals,
            long totalVisits,
            LocalDateTime lastVisit,
            List<ClassSummary> classes
    ) {}

    public record StudentProfile(String id, String firstname, String lastname, String email, String phone, LocalDate birthdate, Double height, Double weight, String gender, boolean active) {}
    public record MembershipSummary(String id, String type, String status, LocalDateTime startDate, LocalDateTime endDate, Integer visitsLeft, Integer durationMonths) {}
    public record PaymentSummary(String id, BigDecimal amount, String currency, String status, String method, LocalDateTime paymentDate, LocalDateTime dueDate, LocalDateTime paidAt, String description, String membershipId) {}
    public record ContractSummary(String id, String title, String version, boolean active, String membershipId, LocalDateTime acceptedAt, String acceptedByUserId) {}
    public record WorkoutSummary(String id, String planId, String planName, String status, LocalDateTime assignedDate, LocalDateTime startDate, LocalDateTime endDate, Double completionPercentage) {}
    public record MealPlanSummary(String id, LocalDate planDate, Integer totalCalories, Integer targetCalories, String notes) {}
    public record MeasurementSummary(String id, LocalDateTime measurementDate, Double weight, Double bodyFatPercentage, Double muscleMass, Double bmi, Integer bmr, Double bodyWaterPercentage) {}
    public record GoalSummary(String id, String title, String type, String status, Double startValue, Double currentValue, Double targetValue, String unit, Double progressPercentage, LocalDateTime startDate, LocalDateTime targetDate, LocalDateTime completionDate) {}
    public record ClassSummary(String id, String name, String dayOfWeek, String startTime, LocalDate startDate, LocalDate endDate) {}
}
