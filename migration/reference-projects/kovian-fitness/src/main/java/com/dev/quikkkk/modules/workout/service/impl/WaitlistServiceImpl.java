package com.dev.quikkkk.modules.workout.service.impl;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.exception.ResourceNotFoundException;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import com.dev.quikkkk.modules.user.utils.ClientProfileUtils;
import com.dev.quikkkk.modules.membership.entity.Membership;
import com.dev.quikkkk.modules.membership.enums.MembershipStatus;
import com.dev.quikkkk.modules.membership.enums.MembershipType;
import com.dev.quikkkk.modules.membership.repository.IMembershipRepository;
import com.dev.quikkkk.modules.workout.dto.response.WaitlistResponse;
import com.dev.quikkkk.modules.workout.entity.SessionWaitlist;
import com.dev.quikkkk.modules.workout.entity.TrainingSession;
import com.dev.quikkkk.modules.workout.enums.TrainingStatus;
import com.dev.quikkkk.modules.workout.enums.TrainingType;
import com.dev.quikkkk.modules.workout.enums.WaitlistStatus;
import com.dev.quikkkk.modules.workout.mapper.WaitlistMapper;
import com.dev.quikkkk.modules.workout.repository.ITrainingSessionRepository;
import com.dev.quikkkk.modules.workout.repository.IWaitlistRepository;
import com.dev.quikkkk.modules.workout.service.IWaitlistService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

import static com.dev.quikkkk.core.enums.ErrorCode.CLIENT_ALREADY_IN_WAITLIST;
import static com.dev.quikkkk.core.enums.ErrorCode.CLIENT_ALREADY_JOINED_SESSION;
import static com.dev.quikkkk.core.enums.ErrorCode.SESSION_HAS_AVAILABLE_SLOTS;
import static com.dev.quikkkk.core.enums.ErrorCode.SESSION_NOT_FOUND;
import static com.dev.quikkkk.core.enums.ErrorCode.SESSION_NOT_JOINABLE;
import static com.dev.quikkkk.core.enums.ErrorCode.WAITLIST_NOT_ALLOWED_FOR_PERSONAL;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class WaitlistServiceImpl implements IWaitlistService {
    private final IWaitlistRepository waitlistRepository;
    private final ITrainingSessionRepository trainingSessionRepository;
    private final WaitlistMapper waitlistMapper;
    private final ClientProfileUtils clientProfileUtils;
    private final IMembershipRepository membershipRepository;

    @Override
    public WaitlistResponse joinWaitlist(String sessionId) {
        TrainingSession session = findSessionById(sessionId);
        if (session.getStatus() != TrainingStatus.SCHEDULED) throw new BusinessException(SESSION_NOT_JOINABLE);
        if (session.getType() == TrainingType.PERSONAL) throw new BusinessException(WAITLIST_NOT_ALLOWED_FOR_PERSONAL);

        ClientProfile client = clientProfileUtils.getCurrentClientProfile();
        Membership membership = membershipRepository.findMembershipByClientIdAndStatus(client.getId(), MembershipStatus.ACTIVE)
                .orElseThrow(() -> new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.NO_ACTIVE_MEMBERSHIP));
        if (membership.getStatus() == MembershipStatus.FROZEN
                || (membership.getEndDate() != null && membership.getEndDate().isBefore(session.getStartTime()))) {
            throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.MEMBERSHIP_EXPIRED);
        }
        if (membership.getType() == MembershipType.VISITS
                && (membership.getVisitsLeft() == null || membership.getVisitsLeft() <= 0)) {
            throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.VISITS_LIMIT_REACHED);
        }
        Set<ClientProfile> clients = session.getClients();
        if (clients.size() < session.getMaxParticipants()) throw new BusinessException(SESSION_HAS_AVAILABLE_SLOTS);
        if (clients.stream().anyMatch(c -> c.getId().equals(client.getId()))) throw new BusinessException(CLIENT_ALREADY_JOINED_SESSION);
        if (waitlistRepository.existsBySessionIdAndClientIdAndStatus(sessionId, client.getId(), WaitlistStatus.WAITING))
            throw new BusinessException(CLIENT_ALREADY_IN_WAITLIST);

        Integer maxPosition = waitlistRepository.findMaxPositionBySessionIdAndStatus(sessionId, WaitlistStatus.WAITING);
        int newPosition = (maxPosition == null ? 0 : maxPosition) + 1;
        SessionWaitlist waitlist = waitlistMapper.toEntity(session, client, newPosition);
        waitlistRepository.save(waitlist);
        log.info("Client {} joined waitlist for session {} at position {}", client.getId(), sessionId, newPosition);
        return waitlistMapper.toResponse(waitlist);
    }

    @Override
    public void leaveWaitlist(String sessionId) {
        TrainingSession session = findSessionById(sessionId);
        ClientProfile client = clientProfileUtils.getCurrentClientProfile();
        SessionWaitlist waitlist = waitlistRepository.findBySessionIdAndClientIdAndStatus(sessionId, client.getId(), WaitlistStatus.WAITING)
                .orElseThrow(() -> new ResourceNotFoundException("You are not on the waiting list for this session"));

        int cancelledPosition = waitlist.getPosition();
        // Remove the cancelled queue entry so its unique position can be reused.
        waitlistRepository.delete(waitlist);

        List<SessionWaitlist> remainingWaitlist = waitlistRepository
                .findBySessionIdAndStatusAndPositionGreaterThanOrderByPositionAsc(sessionId, WaitlistStatus.WAITING, cancelledPosition);
        for (SessionWaitlist entry : remainingWaitlist) entry.setPosition(entry.getPosition() - 1);
        waitlistRepository.saveAll(remainingWaitlist);

        log.info("Client {} left waitlist for session {}. Shifted {} users up.", client.getId(), session.getId(), remainingWaitlist.size());
    }

    @Override
    @Transactional(readOnly = true)
    public List<WaitlistResponse> getMyWaitlist() {
        ClientProfile client = clientProfileUtils.getCurrentClientProfile();
        return waitlistRepository.findByClientIdAndStatusOrderByJoinedAtAsc(client.getId(), WaitlistStatus.WAITING)
                .stream().map(waitlistMapper::toResponse).toList();
    }

    private TrainingSession findSessionById(String sessionId) {
        return trainingSessionRepository.findByIdWithPessimisticLock(sessionId)
                .orElseThrow(() -> new BusinessException(SESSION_NOT_FOUND));
    }
}
