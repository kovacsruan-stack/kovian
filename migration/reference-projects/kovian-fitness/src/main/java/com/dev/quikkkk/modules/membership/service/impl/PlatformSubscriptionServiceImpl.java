package com.dev.quikkkk.modules.membership.service.impl;

import com.dev.quikkkk.core.dto.PageResponse;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.utils.PaginationUtils;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.membership.dto.request.CreatePlatformSubscriptionRequest;
import com.dev.quikkkk.modules.membership.dto.response.PlatformSubscriptionResponse;
import com.dev.quikkkk.modules.membership.entity.PlatformSubscription;
import com.dev.quikkkk.modules.membership.enums.PlatformSubscriptionStatus;
import com.dev.quikkkk.modules.membership.repository.IPlatformSubscriptionRepository;
import com.dev.quikkkk.modules.membership.service.IPlatformSubscriptionService;
import com.dev.quikkkk.modules.user.entity.Role;
import com.dev.quikkkk.modules.user.entity.User;
import com.dev.quikkkk.modules.user.repository.IUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static com.dev.quikkkk.core.enums.ErrorCode.PLATFORM_SUBSCRIPTION_NOT_FOUND;
import static com.dev.quikkkk.core.enums.ErrorCode.PLATFORM_SUBSCRIPTION_ADMIN_EXEMPT;
import static com.dev.quikkkk.core.enums.ErrorCode.PLATFORM_SUBSCRIPTION_ALREADY_EXISTS;
import static com.dev.quikkkk.core.enums.ErrorCode.PLATFORM_SUBSCRIPTION_INVALID_STATUS;
import static com.dev.quikkkk.core.enums.ErrorCode.USER_NOT_FOUND;

@Service
@RequiredArgsConstructor
public class PlatformSubscriptionServiceImpl implements IPlatformSubscriptionService {
    private final IPlatformSubscriptionRepository repository;
    private final IUserRepository userRepository;

    @Override
    @Transactional
    public PlatformSubscriptionResponse createPending(CreatePlatformSubscriptionRequest request) {
        User user = userRepository.findById(request.userId())
                .orElseThrow(() -> new BusinessException(USER_NOT_FOUND));

        if (!user.isEnabled()) {
            throw new BusinessException(PLATFORM_SUBSCRIPTION_INVALID_STATUS);
        }
        if (user.getRoles().stream().anyMatch(r -> "ADMIN".equals(r.getName()))) {
            throw new BusinessException(PLATFORM_SUBSCRIPTION_ADMIN_EXEMPT);
        }
        if (repository.existsByUserIdAndStatus(user.getId(), PlatformSubscriptionStatus.ACTIVE)
                || repository.existsByUserIdAndStatus(user.getId(), PlatformSubscriptionStatus.PENDING)) {
            throw new BusinessException(PLATFORM_SUBSCRIPTION_ALREADY_EXISTS);
        }

        PlatformSubscription subscription = PlatformSubscription.builder()
                .user(user)
                .status(PlatformSubscriptionStatus.PENDING)
                .monthlyPrice(request.monthlyPrice())
                .currency(request.currency())
                .build();

        return toResponse(repository.save(subscription));
    }

    @Override
    @Transactional
    public PlatformSubscriptionResponse activate(String subscriptionId) {
        PlatformSubscription subscription = repository.findByIdForUpdate(subscriptionId)
                .orElseThrow(() -> new BusinessException(PLATFORM_SUBSCRIPTION_NOT_FOUND));
        if (subscription.getStatus() != PlatformSubscriptionStatus.PENDING) {
            throw new BusinessException(PLATFORM_SUBSCRIPTION_INVALID_STATUS);
        }
        LocalDateTime now = LocalDateTime.now();
        subscription.setStatus(PlatformSubscriptionStatus.ACTIVE);
        subscription.setCurrentPeriodStart(now);
        subscription.setCurrentPeriodEnd(now.plusMonths(1));
        subscription.setCancelledAt(null);
        return toResponse(repository.save(subscription));
    }

    @Override
    @Transactional
    public PlatformSubscriptionResponse renew(String subscriptionId) {
        PlatformSubscription subscription = repository.findByIdForUpdate(subscriptionId)
                .orElseThrow(() -> new BusinessException(PLATFORM_SUBSCRIPTION_NOT_FOUND));
        if (subscription.getStatus() != PlatformSubscriptionStatus.ACTIVE
                && subscription.getStatus() != PlatformSubscriptionStatus.EXPIRED) {
            throw new BusinessException(PLATFORM_SUBSCRIPTION_INVALID_STATUS);
        }
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime start = subscription.getCurrentPeriodEnd() != null
                && subscription.getCurrentPeriodEnd().isAfter(now)
                ? subscription.getCurrentPeriodEnd()
                : now;
        subscription.setStatus(PlatformSubscriptionStatus.ACTIVE);
        subscription.setCurrentPeriodStart(start);
        subscription.setCurrentPeriodEnd(start.plusMonths(1));
        subscription.setCancelledAt(null);
        return toResponse(repository.save(subscription));
    }

    @Override
    @Transactional
    public PlatformSubscriptionResponse cancel(String subscriptionId) {
        PlatformSubscription subscription = repository.findByIdForUpdate(subscriptionId)
                .orElseThrow(() -> new BusinessException(PLATFORM_SUBSCRIPTION_NOT_FOUND));
        if (subscription.getStatus() == PlatformSubscriptionStatus.CANCELLED) {
            throw new BusinessException(PLATFORM_SUBSCRIPTION_INVALID_STATUS);
        }
        subscription.setStatus(PlatformSubscriptionStatus.CANCELLED);
        subscription.setCancelledAt(LocalDateTime.now());
        return toResponse(repository.save(subscription));
    }

    @Override
    @Transactional(readOnly = true)
    public PlatformSubscriptionResponse getMySubscription() {
        String userId = SecurityUtils.getCurrentUserId();
        return repository.findTopByUserIdOrderByCreatedDateDesc(userId)
                .map(this::toResponse)
                .orElseThrow(() -> new BusinessException(PLATFORM_SUBSCRIPTION_NOT_FOUND));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<PlatformSubscriptionResponse> getAll(int page, int size) {
        Pageable pageable = PaginationUtils.createPageRequest(page, size, "createdDate");
        return PaginationUtils.toPageResponse(repository.findAllByOrderByCreatedDateDesc(pageable), this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasActiveSubscription(String userId) {
        return repository.findByUserIdAndStatus(userId, PlatformSubscriptionStatus.ACTIVE)
                .filter(s -> s.getCurrentPeriodEnd() == null || s.getCurrentPeriodEnd().isAfter(LocalDateTime.now()))
                .isPresent();
    }

    @Override
    @Transactional
    public int expireSubscriptions() {
        return repository.expireActiveSubscriptions(
                PlatformSubscriptionStatus.ACTIVE,
                PlatformSubscriptionStatus.EXPIRED,
                LocalDateTime.now()
        );
    }

    private PlatformSubscription find(String id) {
        return repository.findById(id).orElseThrow(() -> new BusinessException(PLATFORM_SUBSCRIPTION_NOT_FOUND));
    }

    private PlatformSubscriptionResponse toResponse(PlatformSubscription s) {
        String role = s.getUser().getRoles().stream()
                .map(Role::getName)
                .findFirst()
                .orElse(null);
        return new PlatformSubscriptionResponse(
                s.getId(),
                s.getUser().getId(),
                s.getUser().getEmail(),
                role,
                s.getStatus(),
                s.getMonthlyPrice(),
                s.getCurrency(),
                s.getCurrentPeriodStart(),
                s.getCurrentPeriodEnd(),
                s.getCancelledAt()
        );
    }
}
