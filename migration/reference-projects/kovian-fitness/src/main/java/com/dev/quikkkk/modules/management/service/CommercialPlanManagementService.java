package com.dev.quikkkk.modules.management.service;

import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.management.dto.CreatePlanRequest;
import com.dev.quikkkk.modules.management.dto.PlanResponse;
import com.dev.quikkkk.modules.management.entity.CommercialPlan;
import com.dev.quikkkk.modules.management.repository.ICommercialPlanRepository;
import com.dev.quikkkk.modules.management.repository.IContractTemplateRepository;
import com.dev.quikkkk.modules.membership.enums.MembershipType;
import com.dev.quikkkk.modules.membership.repository.IMembershipRepository;
import com.dev.quikkkk.modules.user.entity.TrainerProfile;
import com.dev.quikkkk.modules.user.repository.ITrainerProfileRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

@Service
public class CommercialPlanManagementService {

    private static final String AVAILABLE = "AVAILABLE";
    private static final String CLOSED = "CLOSED";
    private static final String BRAZIL = "BRAZIL";

    private final ICommercialPlanRepository planRepository;
    private final IContractTemplateRepository contractTemplateRepository;
    private final ITrainerProfileRepository trainerRepository;
    private final IMembershipRepository membershipRepository;

    public CommercialPlanManagementService(
            ICommercialPlanRepository planRepository,
            IContractTemplateRepository contractTemplateRepository,
            ITrainerProfileRepository trainerRepository,
            IMembershipRepository membershipRepository
    ) {
        this.planRepository = planRepository;
        this.contractTemplateRepository = contractTemplateRepository;
        this.trainerRepository = trainerRepository;
        this.membershipRepository = membershipRepository;
    }

    @Transactional(readOnly = true)
    public List<PlanResponse> getPlans() {
        List<CommercialPlan> plans;
        if (SecurityUtils.isAdmin()) {
            plans = planRepository.findAllByOrderByCreatedDateDesc();
        } else {
            String trainerId = currentTrainer().getId();
            plans = planRepository.findAllByTrainerIdOrderByCreatedDateDesc(trainerId);
        }
        return plans.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<PlanResponse> getAvailablePlans(String trainerId) {
        List<CommercialPlan> plans = trainerId == null || trainerId.isBlank()
                ? planRepository.findAllByActiveTrueOrderByCreatedDateDesc()
                : planRepository.findAllByTrainerIdAndActiveTrueOrderByCreatedDateDesc(trainerId);

        return plans.stream()
                .filter(plan -> !CLOSED.equalsIgnoreCase(plan.getSalesStatus()))
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public PlanResponse createPlan(CreatePlanRequest request) {
        validatePlanRules(
                request.membershipType(), request.visitLimit(), request.sessionsPerWeek(),
                request.replacementEnabled(), request.replacementCredits(),
                request.replacementValidityDays(), request.cancellationWindowHours(),
                request.salesStatus(), request.marketRegion()
        );

        String templateId = normalize(request.contractTemplateId());
        if (templateId != null && !contractTemplateRepository.existsById(templateId)) {
            throw new IllegalArgumentException("Modelo de contrato não encontrado.");
        }

        TrainerProfile trainer = resolveTrainerForCreate(request.trainerId());
        CommercialPlan plan = toPlan(request, templateId, true);
        plan.setTrainer(trainer);
        plan.setCreatedBy(SecurityUtils.getCurrentUserId());

        return toResponse(planRepository.save(plan));
    }

    @Transactional
    public PlanResponse updatePlan(String id, CreatePlanRequest request) {
        validatePlanRules(
                request.membershipType(), request.visitLimit(), request.sessionsPerWeek(),
                request.replacementEnabled(), request.replacementCredits(),
                request.replacementValidityDays(), request.cancellationWindowHours(),
                request.salesStatus(), request.marketRegion()
        );

        CommercialPlan plan = planRepository.findById(id).orElseThrow();
        ensureCanManage(plan);
        ensurePlanNotContracted(plan.getId());

        String templateId = normalize(request.contractTemplateId());
        if (templateId != null && !contractTemplateRepository.existsById(templateId)) {
            throw new IllegalArgumentException("Modelo de contrato não encontrado.");
        }

        int durationMonths = request.membershipType() == MembershipType.YEARLY ? 12 : 1;
        int visitLimit = request.membershipType() == MembershipType.VISITS ? request.visitLimit() : 0;

        plan.setName(request.name().trim());
        plan.setDescription(normalize(request.description()));
        plan.setMembershipType(request.membershipType());
        plan.setPrice(request.price());
        plan.setDurationMonths(durationMonths);
        plan.setVisitLimit(visitLimit);
        plan.setSessionsPerWeek(request.sessionsPerWeek());
        plan.setModality(normalize(request.modality()));
        plan.setContractTemplateId(templateId);
        plan.setReplacementEnabled(Boolean.TRUE.equals(request.replacementEnabled()));
        plan.setReplacementCredits(Boolean.TRUE.equals(request.replacementEnabled()) ? request.replacementCredits() : 0);
        plan.setReplacementValidityDays(request.replacementValidityDays());
        plan.setCancellationWindowHours(request.cancellationWindowHours());
        plan.setSalesStatus(normalize(request.salesStatus()) == null ? AVAILABLE : request.salesStatus().trim().toUpperCase());
        plan.setMarketRegion(normalize(request.marketRegion()) == null ? BRAZIL : request.marketRegion().trim().toUpperCase());

        return toResponse(planRepository.save(plan));
    }

    @Transactional
    public PlanResponse setPlanActive(String id, boolean active) {
        CommercialPlan plan = planRepository.findById(id).orElseThrow();
        ensureCanManage(plan);
        plan.setActive(active);
        if (!active) {
            plan.setSalesStatus(CLOSED);
        }
        return toResponse(planRepository.save(plan));
    }

    private TrainerProfile resolveTrainerForCreate(String requestedTrainerId) {
        if (SecurityUtils.isAdmin()) {
            String trainerId = normalize(requestedTrainerId);
            if (trainerId == null) {
                throw new IllegalArgumentException("O treinador responsável é obrigatório para administradores.");
            }
            TrainerProfile trainer = trainerRepository.findById(trainerId).orElseThrow();
            if (!trainer.isActive()) {
                throw new IllegalArgumentException("O treinador selecionado está inativo.");
            }
            return trainer;
        }

        TrainerProfile current = currentTrainer();
        if (requestedTrainerId != null && !requestedTrainerId.isBlank()
                && !current.getId().equals(requestedTrainerId.trim())) {
            throw new AccessDeniedException("Treinador sem permissão para definir outro responsável.");
        }
        if (!current.isActive()) {
            throw new AccessDeniedException("Treinador inativo.");
        }
        return current;
    }

    private TrainerProfile currentTrainer() {
        return trainerRepository.findTrainerProfileByUserId(SecurityUtils.getCurrentUserId()).orElseThrow();
    }

    private void ensurePlanNotContracted(String planId) {
        if (membershipRepository.existsByPlanId(planId)) {
            throw new IllegalStateException("O plano não pode ser alterado depois de ser utilizado em uma contratação.");
        }
    }

    private void ensureCanManage(CommercialPlan plan) {
        if (SecurityUtils.isAdmin()) {
            return;
        }
        String currentUserId = SecurityUtils.getCurrentUserId();
        if (currentUserId == null || plan.getTrainer() == null
                || plan.getTrainer().getUser() == null
                || !currentUserId.equals(plan.getTrainer().getUser().getId())) {
            throw new AccessDeniedException("Usuário sem permissão para alterar este plano.");
        }
    }

    private CommercialPlan toPlan(CreatePlanRequest request, String templateId, boolean active) {
        int durationMonths = request.membershipType() == MembershipType.YEARLY ? 12 : 1;
        int visitLimit = request.membershipType() == MembershipType.VISITS ? request.visitLimit() : 0;
        int credits = Boolean.TRUE.equals(request.replacementEnabled()) ? request.replacementCredits() : 0;

        return CommercialPlan.builder()
                .name(request.name().trim())
                .description(normalize(request.description()))
                .membershipType(request.membershipType())
                .price(request.price())
                .durationMonths(durationMonths)
                .visitLimit(visitLimit)
                .sessionsPerWeek(request.sessionsPerWeek())
                .modality(normalize(request.modality()))
                .contractTemplateId(templateId)
                .replacementEnabled(Boolean.TRUE.equals(request.replacementEnabled()))
                .replacementCredits(credits)
                .replacementValidityDays(request.replacementValidityDays())
                .cancellationWindowHours(request.cancellationWindowHours())
                .salesStatus(normalize(request.salesStatus()) == null ? AVAILABLE : request.salesStatus().trim().toUpperCase())
                .marketRegion(normalize(request.marketRegion()) == null ? BRAZIL : request.marketRegion().trim().toUpperCase())
                .active(active)
                .build();
    }

    private PlanResponse toResponse(CommercialPlan plan) {
        return new PlanResponse(
                plan.getId(), plan.getName(), plan.getDescription(), plan.getMembershipType(),
                plan.getPrice(), plan.getDurationMonths(), plan.getVisitLimit(), plan.getSessionsPerWeek(),
                plan.getModality(), plan.getContractTemplateId(), plan.isReplacementEnabled(),
                plan.getReplacementCredits(), plan.getReplacementValidityDays(),
                plan.getCancellationWindowHours(), plan.getSalesStatus(), plan.getMarketRegion(),
                plan.isActive(), plan.getTrainerId()
        );
    }

    private static void validatePlanRules(
            MembershipType type, Integer visitLimit, Integer sessionsPerWeek,
            Boolean replacementEnabled, Integer replacementCredits, Integer replacementValidityDays,
            Integer cancellationWindowHours, String salesStatus, String marketRegion
    ) {
        if (type == MembershipType.VISITS && (visitLimit == null || visitLimit < 1)) {
            throw new IllegalArgumentException("Planos por visitas precisam de um limite de visitas maior que zero.");
        }
        if (sessionsPerWeek != null && sessionsPerWeek < 1) {
            throw new IllegalArgumentException("A frequência semanal deve ser maior que zero.");
        }
        if (Boolean.TRUE.equals(replacementEnabled) && (replacementCredits == null || replacementCredits < 1)) {
            throw new IllegalArgumentException("Informe pelo menos 1 crédito de reposição quando a reposição estiver ativa.");
        }
        if (replacementValidityDays == null || replacementValidityDays < 1 || replacementValidityDays > 365) {
            throw new IllegalArgumentException("A validade do crédito deve estar entre 1 e 365 dias.");
        }
        if (cancellationWindowHours == null || cancellationWindowHours < 0 || cancellationWindowHours > 168) {
            throw new IllegalArgumentException("A janela de cancelamento deve estar entre 0 e 168 horas.");
        }
        if (!Set.of(AVAILABLE, "CURRENT_ONLY", CLOSED).contains(normalize(salesStatus) == null ? AVAILABLE : salesStatus.trim().toUpperCase())) {
            throw new IllegalArgumentException("Status comercial inválido.");
        }
        if (!Set.of(BRAZIL, "EUROPE", "BOTH").contains(normalize(marketRegion) == null ? BRAZIL : marketRegion.trim().toUpperCase())) {
            throw new IllegalArgumentException("Mercado inválido.");
        }
    }

    private static String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
