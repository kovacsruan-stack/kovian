package com.dev.quikkkk.modules.management.service;

import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.management.dto.*;
import com.dev.quikkkk.modules.management.entity.ClassEnrollment;
import com.dev.quikkkk.modules.management.entity.CommercialPlan;
import com.dev.quikkkk.modules.management.entity.TrainingClass;
import com.dev.quikkkk.modules.management.repository.IClassEnrollmentRepository;
import com.dev.quikkkk.modules.management.repository.ICommercialPlanRepository;
import com.dev.quikkkk.modules.management.repository.ITrainingClassRepository;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import com.dev.quikkkk.modules.user.entity.TrainerProfile;
import com.dev.quikkkk.modules.user.repository.IClientProfileRepository;
import com.dev.quikkkk.modules.user.repository.ITrainerProfileRepository;
import com.dev.quikkkk.modules.workout.entity.TrainingSession;
import com.dev.quikkkk.modules.workout.enums.TrainingStatus;
import com.dev.quikkkk.modules.membership.enums.MembershipStatus;
import com.dev.quikkkk.modules.membership.entity.Membership;
import com.dev.quikkkk.modules.membership.repository.IMembershipRepository;
import com.dev.quikkkk.modules.workout.repository.ITrainingSessionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class ClassManagementService {
    private static final String ACTIVE = "ACTIVE";
    private static final String CANCELLED = "CANCELLED";

    private final ITrainingClassRepository classRepository;
    private final ICommercialPlanRepository planRepository;
    private final IClassEnrollmentRepository enrollmentRepository;
    private final IClientProfileRepository clientRepository;
    private final ITrainerProfileRepository trainerRepository;
    private final ITrainingSessionRepository trainingSessionRepository;
    private final IMembershipRepository membershipRepository;

    public ClassManagementService(ITrainingClassRepository classRepository, ICommercialPlanRepository planRepository,
                                  IClassEnrollmentRepository enrollmentRepository, IClientProfileRepository clientRepository,
                                  ITrainerProfileRepository trainerRepository, ITrainingSessionRepository trainingSessionRepository,
                                  IMembershipRepository membershipRepository) {
        this.classRepository = classRepository;
        this.planRepository = planRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.clientRepository = clientRepository;
        this.trainerRepository = trainerRepository;
        this.trainingSessionRepository = trainingSessionRepository;
        this.membershipRepository = membershipRepository;
    }

    @Transactional(readOnly = true)
    public List<ClassResponse> getClasses() {
        List<TrainingClass> classes = SecurityUtils.isAdmin()
                ? classRepository.findAllByOrderByDayOfWeekAscStartTimeAsc()
                : classRepository.findAllByTrainerIdOrderByDayOfWeekAscStartTimeAsc(currentTrainer().getId());
        return classes.stream().map(this::toClassResponse).toList();
    }

    @Transactional
    public ClassResponse createClass(CreateClassRequest request) {
        TrainerProfile trainer = trainerRepository.findById(request.trainerId()).orElseThrow();
        validateTrainerCanManage(trainer);
        if (!trainer.isActive()) throw conflict("O treinador selecionado está inativo.");
        validateClassTime(request.startTime(), request.durationMinutes());
        if (request.trainingType() == com.dev.quikkkk.modules.workout.enums.TrainingType.PERSONAL && request.maxParticipants() != 1)
            throw conflict("Treinos pessoais devem ter capacidade igual a 1.");

        Set<DayOfWeek> days = request.daysOfWeek() == null || request.daysOfWeek().isEmpty()
                ? Set.of(request.dayOfWeek())
                : new LinkedHashSet<>(request.daysOfWeek());
        LocalDate repeatUntil = request.repeatUntil();
        if (repeatUntil != null && repeatUntil.isBefore(LocalDate.now()))
            throw badRequest("A data final da recorrência não pode estar no passado.");
        int interval = request.recurrenceIntervalWeeks() == null ? 1 : request.recurrenceIntervalWeeks();
        if (interval < 1 || interval > 52)
            throw badRequest("O intervalo de repetição deve estar entre 1 e 52 semanas.");

        TrainingClass trainingClass = TrainingClass.builder()
                .name(request.name().trim())
                .description(normalize(request.description()))
                .trainingType(request.trainingType())
                .dayOfWeek(days.iterator().next())
                .scheduleDays(days)
                .startTime(request.startTime())
                .durationMinutes(request.durationMinutes())
                .maxParticipants(request.maxParticipants())
                .recurrenceIntervalWeeks(interval)
                .repeatUntil(repeatUntil)
                .active(true)
                .trainer(trainer)
                .build();
        return toClassResponse(classRepository.save(trainingClass));
    }

    @Transactional
    public ClassResponse setClassActive(String id, boolean active) {
        TrainingClass trainingClass = classRepository.findByIdForUpdate(id).orElseThrow();
        validateTrainerCanManage(trainingClass.getTrainer());
        trainingClass.setActive(active);
        return toClassResponse(classRepository.save(trainingClass));
    }

    @Transactional
    public GenerateSessionsResponse generateSessions(String classId, GenerateSessionsRequest request) {
        TrainingClass trainingClass = classRepository.findByIdForUpdate(classId).orElseThrow();
        validateTrainerCanManage(trainingClass.getTrainer());
        if (!trainingClass.isActive()) throw conflict("A turma está inativa.");
        if (request.endDate().isBefore(request.startDate()))
            throw badRequest("A data final não pode ser anterior à inicial.");
        if (request.startDate().plusDays(request.maxDays()).isBefore(request.endDate()))
            throw badRequest("O intervalo máximo permitido é de 180 dias.");

        int interval = trainingClass.getRecurrenceIntervalWeeks() == null ? 1 : trainingClass.getRecurrenceIntervalWeeks();
        LocalDate configuredUntil = trainingClass.getRepeatUntil();
        LocalDate effectiveEnd = configuredUntil == null || request.endDate().isBefore(configuredUntil)
                ? request.endDate() : configuredUntil;
        if (effectiveEnd.isBefore(request.startDate()))
            return new GenerateSessionsResponse(classId, trainingClass.getName(), request.startDate(), effectiveEnd, 0, List.of());

        Set<DayOfWeek> days = trainingClass.getScheduleDaySet();
        List<String> sessionIds = new ArrayList<>();
        LocalDate cursor = request.startDate();
        LocalDate anchorMonday = request.startDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDateTime now = LocalDateTime.now();

        while (!cursor.isAfter(effectiveEnd)) {
            long weeks = ChronoUnit.WEEKS.between(anchorMonday,
                    cursor.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)));
            if (weeks % interval == 0 && days.contains(cursor.getDayOfWeek())) {
                LocalDateTime start = LocalDateTime.of(cursor, trainingClass.getStartTime());
                LocalDateTime end = start.plusMinutes(trainingClass.getDurationMinutes());
                if (start.isAfter(now) && !trainingSessionRepository.existsByTrainingClassIdAndStartTime(classId, start)) {
                    TrainingSession session = TrainingSession.builder()
                            .type(trainingClass.getTrainingType())
                            .startTime(start)
                            .endTime(end)
                            .maxParticipants(trainingClass.getMaxParticipants())
                            .status(TrainingStatus.SCHEDULED)
                            .trainingClass(trainingClass)
                            .trainer(trainingClass.getTrainer())
                            .createdBy(trainingClass.getTrainer().getId())
                            .build();
                    sessionIds.add(trainingSessionRepository.save(session).getId());
                }
            }
            cursor = cursor.plusDays(1);
        }
        return new GenerateSessionsResponse(classId, trainingClass.getName(), request.startDate(), effectiveEnd, sessionIds.size(), sessionIds);
    }

    @Transactional(readOnly = true)
    public List<ClassSessionResponse> getClassSessions(String classId, LocalDate startDate, LocalDate endDate) {
        TrainingClass trainingClass = classRepository.findById(classId).orElseThrow();
        validateTrainerCanManage(trainingClass.getTrainer());
        LocalDate start = startDate == null ? LocalDate.now() : startDate;
        LocalDate end = endDate == null ? start.plusDays(42) : endDate;
        if (end.isBefore(start) || end.isAfter(start.plusDays(180)))
            throw badRequest("O período solicitado deve ter no máximo 180 dias.");

        return trainingSessionRepository.findAllByTrainingClassIdAndStartTimeBetweenOrderByStartTimeAsc(
                        classId, start.atStartOfDay(), end.plusDays(1).atStartOfDay().minusNanos(1))
                .stream()
                .map(s -> new ClassSessionResponse(s.getId(), s.getStartTime(), s.getEndTime(), s.getStatus(),
                        s.getClients() == null ? 0 : s.getClients().size(), s.getMaxParticipants()))
                .toList();
    }

    @Transactional
    public EnrollmentResponse enroll(String classId, EnrollmentRequest request) {
        TrainingClass trainingClass = classRepository.findByIdForUpdate(classId).orElseThrow();
        validateTrainerCanManage(trainingClass.getTrainer());
        ClientProfile client = clientRepository.findById(request.clientId()).orElseThrow();
        CommercialPlan plan = planRepository.findById(request.planId()).orElseThrow();

        if (plan.getTrainer() == null || !plan.getTrainer().getId().equals(trainingClass.getTrainer().getId()))
            throw conflict("O plano selecionado não pertence ao treinador desta turma.");
        if (!client.isActive()) throw conflict("O aluno está inativo.");
        if (!trainingClass.isActive()) throw conflict("A turma está inativa.");
        if (!plan.isActive() || "CLOSED".equalsIgnoreCase(plan.getSalesStatus()))
            throw conflict("O plano não está disponível para novas matrículas.");
        Membership membership = membershipRepository.findMembershipByClientIdAndStatus(
                        client.getId(), MembershipStatus.ACTIVE)
                .orElseThrow(() -> conflict("O aluno não possui uma contratação ativa para este plano."));
        if (membership.getPlan() == null || !membership.getPlan().getId().equals(plan.getId()))
            throw conflict("A contratação ativa do aluno não corresponde ao plano selecionado.");
        if (membership.getEndDate() != null && membership.getEndDate().isBefore(
                (request.startDate() == null ? LocalDate.now() : request.startDate()).atStartOfDay()))
            throw conflict("A contratação ativa não cobre o período inicial da matrícula.");
        if (request.startDate() != null && request.endDate() != null && request.endDate().isBefore(request.startDate()))
            throw badRequest("A data final não pode ser anterior à data inicial.");

        LocalDate start = (request.startDate() == null ? LocalDate.now() : request.startDate());
        LocalDate end = request.endDate();
        if (end != null && end.isBefore(LocalDate.now()))
            throw badRequest("A data final não pode estar no passado.");
        if (enrollmentRepository.existsByTrainingClassIdAndClientIdAndStatus(classId, request.clientId(), ACTIVE))
            throw conflict("Aluno já está matriculado nesta turma.");

        long activeEnrollments = enrollmentRepository.countByTrainingClassIdAndStatus(classId, ACTIVE);
        if (activeEnrollments >= trainingClass.getMaxParticipants())
            throw conflict("A turma atingiu a capacidade máxima.");

        if (end == null && plan.getDurationMonths() != null && plan.getDurationMonths() > 0)
            end = start.plusMonths(plan.getDurationMonths()).minusDays(1);

        ClassEnrollment saved = enrollmentRepository.save(ClassEnrollment.builder()
                .trainingClass(trainingClass).client(client).plan(plan)
                .startDate(start).endDate(end).status(ACTIVE).build());
        return toEnrollmentResponse(saved);
    }

    @Transactional
    public void cancelEnrollment(String classId, String clientId) {
        TrainingClass trainingClass = classRepository.findById(classId).orElseThrow();
        validateTrainerCanManage(trainingClass.getTrainer());
        enrollmentRepository.findFirstByTrainingClassIdAndClientIdAndStatusOrderByCreatedDateAsc(classId, clientId, ACTIVE)
                .ifPresent(enrollment -> {
                    enrollment.setStatus(CANCELLED);
                    enrollment.setEndDate(LocalDate.now());
                    enrollmentRepository.save(enrollment);
                });
    }

    @Transactional(readOnly = true)
    public List<EnrollmentResponse> getEnrollments(String classId) {
        TrainingClass trainingClass = classRepository.findById(classId).orElseThrow();
        validateTrainerCanManage(trainingClass.getTrainer());
        return enrollmentRepository.findAllByTrainingClassIdAndStatusOrderByCreatedDateAsc(classId, ACTIVE)
                .stream().map(this::toEnrollmentResponse).toList();
    }

    private TrainerProfile currentTrainer() {
        return trainerRepository.findTrainerProfileByUserId(SecurityUtils.getCurrentUserId()).orElseThrow();
    }

    private void validateTrainerCanManage(TrainerProfile trainer) {
        if (SecurityUtils.isAdmin()) return;
        if (!trainer.getUser().getId().equals(SecurityUtils.getCurrentUserId()))
            throw new AccessDeniedException("Treinador sem permissão para esta operação.");
    }

    private ClassResponse toClassResponse(TrainingClass item) {
        long enrolled = enrollmentRepository.countByTrainingClassIdAndStatus(item.getId(), ACTIVE);
        return new ClassResponse(item.getId(), item.getName(), item.getDescription(), item.getTrainingType(),
                item.getScheduleDaysList(), item.getDayOfWeek(), item.getStartTime(), item.getDurationMinutes(),
                item.getMaxParticipants(), enrolled, item.isActive(), item.getTrainer().getId(),
                item.getTrainer().getFirstname() + " " + item.getTrainer().getLastname(),
                item.getRecurrenceIntervalWeeks(), item.getRepeatUntil());
    }

    private EnrollmentResponse toEnrollmentResponse(ClassEnrollment item) {
        return new EnrollmentResponse(item.getId(), item.getClient().getId(),
                item.getClient().getFirstname() + " " + item.getClient().getLastname(),
                item.getPlan() == null ? null : item.getPlan().getId(),
                item.getPlan() == null ? null : item.getPlan().getName(),
                item.getStartDate(), item.getEndDate(), item.getStatus());
    }

    private static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private static String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static void validateClassTime(LocalTime startTime, int durationMinutes) {
        if (startTime.toSecondOfDay() + durationMinutes * 60L > 86400L)
            throw new IllegalArgumentException("O horário da turma ultrapassa o limite diário.");
    }
}
