package com.dev.quikkkk.modules.membership.service.impl;

import com.dev.quikkkk.core.dto.PageResponse;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.utils.PaginationUtils;
import com.dev.quikkkk.modules.management.entity.CommercialPlan;
import com.dev.quikkkk.modules.management.entity.Contract;
import com.dev.quikkkk.modules.management.entity.ContractTemplate;
import com.dev.quikkkk.modules.management.repository.IContractRepository;
import com.dev.quikkkk.modules.management.repository.IContractTemplateRepository;
import com.dev.quikkkk.modules.management.repository.ICommercialPlanRepository;
import com.dev.quikkkk.modules.membership.dto.request.CreateMembershipRequest;
import com.dev.quikkkk.modules.membership.dto.request.ExtendMembershipRequest;
import com.dev.quikkkk.modules.membership.dto.response.MembershipHistoryResponse;
import com.dev.quikkkk.modules.membership.dto.response.MembershipResponse;
import com.dev.quikkkk.modules.membership.dto.response.MembershipValidationResponse;
import com.dev.quikkkk.modules.membership.entity.Membership;
import com.dev.quikkkk.modules.membership.entity.Payment;
import com.dev.quikkkk.modules.membership.enums.MembershipStatus;
import com.dev.quikkkk.modules.membership.enums.MembershipType;
import com.dev.quikkkk.modules.membership.enums.PaymentStatus;
import com.dev.quikkkk.modules.membership.mapper.MembershipMapper;
import com.dev.quikkkk.modules.membership.repository.IMembershipRepository;
import com.dev.quikkkk.modules.membership.service.IMembershipService;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import com.dev.quikkkk.modules.user.repository.IClientProfileRepository;
import com.dev.quikkkk.modules.user.utils.ClientProfileUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import static com.dev.quikkkk.core.enums.ErrorCode.CLIENT_ALREADY_HAS_ACTIVE_MEMBERSHIP;
import static com.dev.quikkkk.core.enums.ErrorCode.CLIENT_PROFILE_NOT_FOUND;
import static com.dev.quikkkk.core.enums.ErrorCode.MEMBERSHIP_DURATION_REQUIRED;
import static com.dev.quikkkk.core.enums.ErrorCode.MEMBERSHIP_END_DATE_MISSING;
import static com.dev.quikkkk.core.enums.ErrorCode.MEMBERSHIP_NOT_FOUND;
import static com.dev.quikkkk.core.enums.ErrorCode.MEMBERSHIP_NOT_FROZEN;
import static com.dev.quikkkk.core.enums.ErrorCode.MEMBERSHIP_STATUS_NOT_ACTIVATABLE;
import static com.dev.quikkkk.core.enums.ErrorCode.MEMBERSHIP_STATUS_NOT_CANCELLABLE;
import static com.dev.quikkkk.core.enums.ErrorCode.MEMBERSHIP_STATUS_NOT_EXTENDABLE;
import static com.dev.quikkkk.core.enums.ErrorCode.MEMBERSHIP_STATUS_NOT_FREEZABLE;
import static com.dev.quikkkk.core.enums.ErrorCode.MEMBERSHIP_TYPE_NOT_EXTENDABLE;
import static com.dev.quikkkk.core.enums.ErrorCode.MEMBERSHIP_TYPE_NOT_FREEZABLE;
import static com.dev.quikkkk.core.enums.ErrorCode.MEMBERSHIP_VISITS_REQUIRED;
import static com.dev.quikkkk.core.enums.ErrorCode.NO_ACTIVE_MEMBERSHIP;

@Service @RequiredArgsConstructor @Slf4j
public class MembershipServiceImpl implements IMembershipService {
    private final IMembershipRepository membershipRepository;
    private final IClientProfileRepository clientProfileRepository;
    private final MembershipMapper membershipMapper;
    private final ClientProfileUtils clientProfileUtils;
    private final ICommercialPlanRepository planRepository;
    private final IContractTemplateRepository contractTemplateRepository;
    private final IContractRepository contractRepository;

    @Override @Transactional
    public MembershipResponse createMembership(CreateMembershipRequest request) {
        ClientProfile client = clientProfileRepository.findByIdForUpdate(request.getClientId())
                .orElseThrow(() -> new BusinessException(CLIENT_PROFILE_NOT_FOUND));
        validateCreateRequest(request);
        if (membershipRepository.existsByClientIdAndStatus(client.getId(), MembershipStatus.CREATED)) {
            throw new IllegalStateException("O cliente já possui uma contratação pendente.");
        }
        CommercialPlan plan = null;
        if (request.getPlanId() != null && !request.getPlanId().isBlank()) {
            plan = planRepository.findById(request.getPlanId()).orElseThrow(() -> new IllegalArgumentException("Plano não encontrado."));
            if (!plan.isActive() || "CLOSED".equalsIgnoreCase(plan.getSalesStatus())) throw new IllegalArgumentException("O plano não está disponível para contratação.");
            if (plan.getMembershipType() != request.getType()) throw new IllegalArgumentException("O tipo da contratação não corresponde ao plano selecionado.");
            if (plan.getContractTemplateId() == null || plan.getContractTemplateId().isBlank()) throw new IllegalArgumentException("O plano precisa ter um contrato associado antes da contratação.");
            ContractTemplate template = contractTemplateRepository.findById(plan.getContractTemplateId()).orElseThrow(() -> new IllegalArgumentException("Contrato do plano não encontrado."));
            if (!template.isActive()) throw new IllegalArgumentException("O contrato associado ao plano está inativo.");
        }
        Integer duration = plan != null ? plan.getDurationMonths() : request.getDurationMonths();
        Integer visits = plan != null ? plan.getVisitLimit() : request.getVisitsLimit();
        Membership membership = membershipMapper.toEntity(request.getType(), MembershipStatus.CREATED, null, null, visits, duration, client, plan);
        membershipRepository.save(membership);
        if (plan != null) createPendingContract(membership, client, plan);
        return membershipMapper.toResponse(membership);
    }

    @Override @Transactional
    public MembershipResponse createMembershipForCurrentClient(CreateMembershipRequest request) {
        ClientProfile client = clientProfileUtils.getCurrentClientProfile();
        if (request.getPlanId() == null || request.getPlanId().isBlank()) {
            throw new IllegalArgumentException("A contratação pelo aluno exige um plano comercial.");
        }
        CommercialPlan plan = planRepository.findById(request.getPlanId())
                .orElseThrow(() -> new IllegalArgumentException("Plano não encontrado."));
        if (plan.getTrainer() == null) {
            throw new IllegalArgumentException("O plano não possui treinador responsável.");
        }
        if (!plan.isActive() || "CLOSED".equalsIgnoreCase(plan.getSalesStatus())) {
            throw new IllegalArgumentException("O plano não está disponível para contratação.");
        }
        if (plan.getMembershipType() != request.getType()) {
            throw new IllegalArgumentException("O tipo da contratação não corresponde ao plano selecionado.");
        }
        return createMembership(CreateMembershipRequest.builder()
                .clientId(client.getId())
                .type(request.getType())
                .planId(plan.getId())
                .durationMonths(request.getDurationMonths())
                .visitsLimit(request.getVisitsLimit())
                .build());
    }

    @Override @Transactional
    public MembershipResponse activateMembership(String membershipId) {
        Membership membership = findMembershipById(membershipId);
        if (membership.getStatus() != MembershipStatus.CREATED) throw new BusinessException(MEMBERSHIP_STATUS_NOT_ACTIVATABLE);
        ensureContractAccepted(membership);
        validateClientHasNoActiveMembership(membership);
        membership.setStatus(MembershipStatus.ACTIVE); membership.setStartDate(LocalDateTime.now());
        if (membership.getType() != MembershipType.VISITS) initializeMembershipPeriod(membership);
        membershipRepository.save(membership); return membershipMapper.toResponse(membership);
    }
    @Override @Transactional public MembershipResponse freezeMembership(String membershipId) { Membership membership=findMembershipById(membershipId); if(membership.getType()==MembershipType.VISITS)throw new BusinessException(MEMBERSHIP_TYPE_NOT_FREEZABLE);if(membership.getStatus()!=MembershipStatus.ACTIVE)throw new BusinessException(MEMBERSHIP_STATUS_NOT_FREEZABLE);membership.setStatus(MembershipStatus.FROZEN);membership.setFreezeDate(LocalDateTime.now());membershipRepository.save(membership);return membershipMapper.toResponse(membership); }
    @Override @Transactional public MembershipResponse unfreezeMembership(String membershipId) { Membership membership=findMembershipById(membershipId);if(membership.getStatus()!=MembershipStatus.FROZEN||membership.getFreezeDate()==null)throw new BusinessException(MEMBERSHIP_NOT_FROZEN);if(membership.getEndDate()!=null)membership.setEndDate(membership.getEndDate().plus(Duration.between(membership.getFreezeDate(),LocalDateTime.now())));membership.setFreezeDate(null);membership.setStatus(MembershipStatus.ACTIVE);membershipRepository.save(membership);return membershipMapper.toResponse(membership); }
    @Override @Transactional public MembershipResponse extendMembership(String membershipId,ExtendMembershipRequest request){Membership membership=findMembershipById(membershipId);if(membership.getType()==MembershipType.VISITS)throw new BusinessException(MEMBERSHIP_TYPE_NOT_EXTENDABLE);if(membership.getStatus()!=MembershipStatus.ACTIVE&&membership.getStatus()!=MembershipStatus.FROZEN)throw new BusinessException(MEMBERSHIP_STATUS_NOT_EXTENDABLE);if(membership.getEndDate()==null)throw new BusinessException(MEMBERSHIP_END_DATE_MISSING);membership.setEndDate(membership.getEndDate().plusMonths(request.getMonths()));membershipRepository.save(membership);return membershipMapper.toResponse(membership);}
    @Override @Transactional public MembershipResponse cancelMembership(String membershipId){Membership membership=findMembershipById(membershipId);if(membership.getStatus()==MembershipStatus.CANCELLED)throw new BusinessException(MEMBERSHIP_STATUS_NOT_CANCELLABLE);if(membership.getStatus()==MembershipStatus.ACTIVE||membership.getStatus()==MembershipStatus.FROZEN){membership.setEndDate(LocalDateTime.now());membership.setFreezeDate(null);}membership.setStatus(MembershipStatus.CANCELLED);membershipRepository.save(membership);return membershipMapper.toResponse(membership);}
    @Override @Transactional(readOnly=true) public PageResponse<MembershipResponse> getMembershipByClientId(int page,int size,String clientId){Pageable pageable=PaginationUtils.createPageRequest(page,size,"createdDate");return PaginationUtils.toPageResponse(membershipRepository.findMembershipsByClientId(clientId,pageable),membershipMapper::toResponse);}
    @Override @Transactional(readOnly=true) public MembershipResponse getMembershipByClientIdAndActive(){ClientProfile client=clientProfileUtils.getCurrentClientProfile();return membershipRepository.findMembershipByClientIdAndStatus(client.getId(),MembershipStatus.ACTIVE).map(membershipMapper::toResponse).orElseThrow(()->new BusinessException(NO_ACTIVE_MEMBERSHIP));}
    @Override @Transactional(readOnly=true) public MembershipHistoryResponse getMembershipClientHistory(){ClientProfile client=clientProfileUtils.getCurrentClientProfile();return membershipMapper.toHistoryResponse(membershipRepository.findAllByClientIdOrderByCreatedDateDesc(client.getId()));}
    @Override @Transactional(readOnly=true) public MembershipValidationResponse validateMembership(String clientId){Optional<Membership> optionalMembership=membershipRepository.findMembershipByClientIdAndStatus(clientId,MembershipStatus.ACTIVE);if(optionalMembership.isEmpty())return MembershipValidationResponse.builder().valid(false).reason("NO_ACTIVE_MEMBERSHIP").build();Membership membership=optionalMembership.get();if(membership.getType()==MembershipType.VISITS&&(membership.getVisitsLeft()==null||membership.getVisitsLeft()<=0))return MembershipValidationResponse.builder().valid(false).reason("VISITS_LIMIT_REACHED").build();if(membership.getEndDate()!=null&&membership.getEndDate().isBefore(LocalDateTime.now()))return MembershipValidationResponse.builder().valid(false).reason("MEMBERSHIP_EXPIRED").build();return MembershipValidationResponse.builder().valid(true).reason("OK").build();}
    @Override @Transactional public void processSuccessfulPayment(String membershipId,Payment payment){Membership membership=findMembershipById(membershipId);if(!membership.getPayments().contains(payment))membership.getPayments().add(payment);if(payment.getStatus()==PaymentStatus.PAID&&membership.getStatus()==MembershipStatus.CREATED){ensureContractAccepted(membership);activateMembershipInternal(membership);}membershipRepository.save(membership);}

    @Override @Transactional
    public int expireOverdueMemberships() {
        return membershipRepository.expireActiveMemberships(LocalDateTime.now());
    }
    private void createPendingContract(Membership membership,ClientProfile client,CommercialPlan plan){ContractTemplate template=contractTemplateRepository.findById(plan.getContractTemplateId()).orElseThrow();contractRepository.save(Contract.builder().title(template.getName()).content(template.getContent()).version(template.getVersion()).active(true).client(client).membership(membership).build());}
    private void ensureContractAccepted(Membership membership){if(membership.getPlan()!=null&&!contractRepository.existsByMembershipIdAndAcceptedAtIsNotNull(membership.getId()))throw new IllegalStateException("O contrato precisa ser aceito antes da ativação da contratação.");}
    private void validateCreateRequest(CreateMembershipRequest request){switch(request.getType()){case VISITS->{if(request.getVisitsLimit()==null&&request.getPlanId()==null)throw new BusinessException(MEMBERSHIP_VISITS_REQUIRED);}case MONTHLY,YEARLY->{if(request.getDurationMonths()==null&&request.getPlanId()==null)throw new BusinessException(MEMBERSHIP_DURATION_REQUIRED);}}}
    private void activateMembershipInternal(Membership membership){validateClientHasNoActiveMembership(membership);membership.setStatus(MembershipStatus.ACTIVE);membership.setStartDate(LocalDateTime.now());if(membership.getType()!=MembershipType.VISITS)initializeMembershipPeriod(membership);}
    private void validateClientHasNoActiveMembership(Membership membership){if(membershipRepository.existsByClientIdAndStatus(membership.getClient().getId(),MembershipStatus.ACTIVE))throw new BusinessException(CLIENT_ALREADY_HAS_ACTIVE_MEMBERSHIP);}
    private void initializeMembershipPeriod(Membership membership){if(membership.getDurationMonths()==null)throw new BusinessException(MEMBERSHIP_DURATION_REQUIRED);membership.setEndDate(membership.getStartDate().plusMonths(membership.getDurationMonths()));}
    private Membership findMembershipById(String membershipId){return membershipRepository.findByIdForUpdate(membershipId).orElseThrow(()->new BusinessException(MEMBERSHIP_NOT_FOUND));}
}
