package com.dev.quikkkk.modules.management.service.impl;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.management.dto.ActiveRequest;
import com.dev.quikkkk.modules.management.dto.ContractResponse;
import com.dev.quikkkk.modules.management.dto.CreateContractRequest;
import com.dev.quikkkk.modules.management.entity.Contract;
import com.dev.quikkkk.modules.management.repository.IContractRepository;
import com.dev.quikkkk.modules.management.service.ContractService;
import com.dev.quikkkk.modules.membership.entity.Membership;
import com.dev.quikkkk.modules.membership.repository.IMembershipRepository;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import com.dev.quikkkk.modules.user.repository.IClientProfileRepository;
import com.dev.quikkkk.modules.user.service.TrainerClientAccessPolicy;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static com.dev.quikkkk.core.enums.ErrorCode.CONTRACT_ALREADY_ACCEPTED;
import static com.dev.quikkkk.core.enums.ErrorCode.CONTRACT_INACTIVE;
import static com.dev.quikkkk.core.enums.ErrorCode.CONTRACT_NOT_FOUND;
import static com.dev.quikkkk.core.enums.ErrorCode.MEMBERSHIP_NOT_FOUND;

@Service
@RequiredArgsConstructor
public class ContractServiceImpl implements ContractService {
    private final IContractRepository contractRepository;
    private final IClientProfileRepository clientRepository;
    private final IMembershipRepository membershipRepository;
    private final TrainerClientAccessPolicy trainerClientAccessPolicy;

    @Override
    @Transactional(readOnly = true)
    public List<ContractResponse> getMine() {
        ClientProfile client = clientRepository.findByUserId(SecurityUtils.getCurrentUserId()).orElseThrow();
        return contractRepository.findAllByClientIdOrderByCreatedDateDesc(client.getId())
                .stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ContractResponse getOne(String contractId) {
        Contract contract = find(contractId);
        authorizeContractAccess(contract);
        return toResponse(contract);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ContractResponse> getByClient(String clientId) {
        return contractRepository.findAllByClientIdOrderByCreatedDateDesc(clientId)
                .stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional
    public ContractResponse create(String clientId, CreateContractRequest request) {
        ClientProfile client = clientRepository.findById(clientId)
                .orElseThrow(() -> new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.CLIENT_PROFILE_NOT_FOUND));

        Membership membership = null;
        if (request.membershipId() != null && !request.membershipId().isBlank()) {
            membership = membershipRepository.findById(request.membershipId())
                    .orElseThrow(() -> new BusinessException(MEMBERSHIP_NOT_FOUND));
            if (!membership.getClient().getId().equals(clientId)) {
                throw new AccessDeniedException("A membership informada não pertence ao cliente do contrato.");
            }
        }

        Contract contract = Contract.builder()
                .title(request.title().trim())
                .content(request.content())
                .version(request.version().trim())
                .active(true)
                .client(client)
                .membership(membership)
                .build();

        return toResponse(contractRepository.save(contract));
    }

    @Override
    @Transactional
    public ContractResponse accept(String contractId) {
        Contract contract = contractRepository.findByIdForUpdate(contractId)
                .orElseThrow(() -> new BusinessException(CONTRACT_NOT_FOUND));

        String userId = SecurityUtils.getCurrentUserId();
        if (!contract.getClient().getUser().getId().equals(userId)) {
            throw new AccessDeniedException("Contrato não pertence ao usuário atual.");
        }
        if (!contract.isActive()) {
            throw new BusinessException(CONTRACT_INACTIVE);
        }
        if (contract.getAcceptedAt() != null) {
            throw new BusinessException(CONTRACT_ALREADY_ACCEPTED);
        }
        if (contract.getMembership() != null
                && contractRepository.existsByMembershipIdAndAcceptedAtIsNotNull(contract.getMembership().getId())) {
            throw new BusinessException(CONTRACT_ALREADY_ACCEPTED);
        }

        contract.setAcceptedAt(LocalDateTime.now());
        contract.setAcceptedByUserId(userId);
        return toResponse(contractRepository.save(contract));
    }

    @Override
    @Transactional
    public ContractResponse setActive(String contractId, ActiveRequest request) {
        Contract contract = find(contractId);
        authorizeContractAccess(contract);
        contract.setActive(request.active());
        return toResponse(contractRepository.save(contract));
    }

    private Contract find(String id) {
        return contractRepository.findById(id)
                .orElseThrow(() -> new BusinessException(CONTRACT_NOT_FOUND));
    }

    private void authorizeContractAccess(Contract contract) {
        if (SecurityUtils.isAdmin()) return;

        if (SecurityUtils.isClient()) {
            if (!contract.getClient().getUser().getId().equals(SecurityUtils.getCurrentUserId())) {
                throw new AccessDeniedException("Contrato não pertence ao usuário atual.");
            }
            return;
        }

        if (!SecurityUtils.isTrainer()
                || !trainerClientAccessPolicy.hasOperationalAccess(
                        SecurityUtils.getCurrentUserId(), contract.getClient().getId())) {
            throw new AccessDeniedException("Sem acesso operacional ao cliente do contrato.");
        }
    }

    private ContractResponse toResponse(Contract contract) {
        return new ContractResponse(
                contract.getId(),
                contract.getTitle(),
                contract.getContent(),
                contract.getVersion(),
                contract.isActive(),
                contract.getClient().getId(),
                contract.getMembership() == null ? null : contract.getMembership().getId(),
                contract.getAcceptedAt(),
                contract.getAcceptedByUserId()
        );
    }
}
