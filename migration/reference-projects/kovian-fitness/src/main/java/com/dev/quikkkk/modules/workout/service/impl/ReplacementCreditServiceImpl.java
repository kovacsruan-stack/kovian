package com.dev.quikkkk.modules.workout.service.impl;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import com.dev.quikkkk.modules.user.repository.IClientProfileRepository;
import com.dev.quikkkk.modules.user.utils.ClientProfileUtils;
import com.dev.quikkkk.modules.workout.dto.response.ReplacementCreditResponse;
import com.dev.quikkkk.modules.workout.entity.ReplacementCredit;
import com.dev.quikkkk.modules.workout.entity.TrainingSession;
import com.dev.quikkkk.modules.workout.enums.ReplacementCreditStatus;
import com.dev.quikkkk.modules.workout.enums.TrainingStatus;
import com.dev.quikkkk.modules.workout.repository.IReplacementCreditRepository;
import com.dev.quikkkk.modules.workout.repository.ITrainingSessionRepository;
import com.dev.quikkkk.modules.workout.service.IReplacementCreditService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.scheduling.annotation.Scheduled;

import java.time.LocalDateTime;
import java.util.List;

import static com.dev.quikkkk.core.enums.ErrorCode.CLIENT_ALREADY_JOINED_SESSION;
import static com.dev.quikkkk.core.enums.ErrorCode.REPLACEMENT_CREDIT_ACCESS_DENIED;
import static com.dev.quikkkk.core.enums.ErrorCode.REPLACEMENT_CREDIT_INVALID;
import static com.dev.quikkkk.core.enums.ErrorCode.REPLACEMENT_CREDIT_NOT_FOUND;
import static com.dev.quikkkk.core.enums.ErrorCode.SESSION_IS_FULL;
import static com.dev.quikkkk.core.enums.ErrorCode.SESSION_NOT_FOUND;
import static com.dev.quikkkk.core.enums.ErrorCode.SESSION_NOT_JOINABLE;
import static com.dev.quikkkk.core.enums.ErrorCode.USER_NOT_FOUND;

@Service
@RequiredArgsConstructor
public class ReplacementCreditServiceImpl implements IReplacementCreditService {
    private static final int CREDIT_VALIDITY_DAYS = 30;

    private final IReplacementCreditRepository creditRepository;
    private final ITrainingSessionRepository sessionRepository;
    private final IClientProfileRepository clientRepository;
    private final ClientProfileUtils clientProfileUtils;

    @Scheduled(cron = "0 20 2 * * *")
    @Transactional
    public void expireAllCreditsScheduled() {
        List<ReplacementCredit> expired = creditRepository.findExpired(ReplacementCreditStatus.AVAILABLE, LocalDateTime.now());
        if (!expired.isEmpty()) {
            expired.forEach(c -> c.setStatus(ReplacementCreditStatus.EXPIRED));
            creditRepository.saveAll(expired);
        }
    }

    @Override
    @Transactional
    public List<ReplacementCreditResponse> getMyCredits() {
        ClientProfile client = clientProfileUtils.getCurrentClientProfile();
        expireCredits(client.getId());
        return creditRepository.findAllByClientIdAndStatusOrderByValidUntilAsc(client.getId(), ReplacementCreditStatus.AVAILABLE)
                .stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional
    public ReplacementCreditResponse useCredit(String creditId, String targetSessionId) {
        ClientProfile client = clientProfileUtils.getCurrentClientProfile();
        ReplacementCredit credit = creditRepository.findByIdForUpdate(creditId)
                .orElseThrow(() -> new BusinessException(REPLACEMENT_CREDIT_NOT_FOUND));
        if (!credit.getClient().getId().equals(client.getId())) throw new BusinessException(REPLACEMENT_CREDIT_ACCESS_DENIED);

        LocalDateTime now = LocalDateTime.now();
        if (credit.getStatus() != ReplacementCreditStatus.AVAILABLE || !credit.getValidUntil().isAfter(now)) {
            if (credit.getStatus() == ReplacementCreditStatus.AVAILABLE && !credit.getValidUntil().isAfter(now)) {
                credit.setStatus(ReplacementCreditStatus.EXPIRED);
                creditRepository.save(credit);
            }
            throw new BusinessException(REPLACEMENT_CREDIT_INVALID);
        }

        TrainingSession target = sessionRepository.findByIdWithPessimisticLock(targetSessionId)
                .orElseThrow(() -> new BusinessException(SESSION_NOT_FOUND));
        if (target.getStatus() != TrainingStatus.SCHEDULED || !target.getStartTime().isAfter(now)) {
            throw new BusinessException(SESSION_NOT_JOINABLE);
        }
        if (target.getClients().stream().anyMatch(c -> c.getId().equals(client.getId()))) {
            throw new BusinessException(CLIENT_ALREADY_JOINED_SESSION);
        }
        if (target.getClients().size() >= target.getMaxParticipants()) throw new BusinessException(SESSION_IS_FULL);

        target.getClients().add(client);
        sessionRepository.save(target);
        credit.setStatus(ReplacementCreditStatus.USED);
        credit.setUsedSession(target);
        credit.setUsedAt(now);
        creditRepository.save(credit);
        return toResponse(credit);
    }

    @Override
    @Transactional
    public void grantCredit(String clientId, String sourceSessionId, String reason) {
        if (creditRepository.existsByClientIdAndSourceSessionId(clientId, sourceSessionId)) return;
        ClientProfile client = clientRepository.findById(clientId)
                .orElseThrow(() -> new BusinessException(USER_NOT_FOUND));
        TrainingSession source = sessionRepository.findById(sourceSessionId)
                .orElseThrow(() -> new BusinessException(SESSION_NOT_FOUND));
        LocalDateTime now = LocalDateTime.now();
        creditRepository.save(ReplacementCredit.builder()
                .client(client)
                .sourceSession(source)
                .status(ReplacementCreditStatus.AVAILABLE)
                .grantedAt(now)
                .validUntil(now.plusDays(CREDIT_VALIDITY_DAYS))
                .reason(reason)
                .build());
    }

    private void expireCredits(String clientId) {
        LocalDateTime now = LocalDateTime.now();
        List<ReplacementCredit> expired = creditRepository
                .findAllByClientIdAndStatusOrderByValidUntilAsc(clientId, ReplacementCreditStatus.AVAILABLE)
                .stream().filter(c -> !c.getValidUntil().isAfter(now)).toList();
        if (expired.isEmpty()) return;
        expired.forEach(c -> c.setStatus(ReplacementCreditStatus.EXPIRED));
        creditRepository.saveAll(expired);
    }

    private ReplacementCreditResponse toResponse(ReplacementCredit c) {
        return ReplacementCreditResponse.builder()
                .id(c.getId())
                .clientId(c.getClient().getId())
                .sourceSessionId(c.getSourceSession().getId())
                .usedSessionId(c.getUsedSession() == null ? null : c.getUsedSession().getId())
                .status(c.getStatus())
                .grantedAt(c.getGrantedAt())
                .validUntil(c.getValidUntil())
                .usedAt(c.getUsedAt())
                .reason(c.getReason())
                .build();
    }
}
