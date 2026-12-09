package com.dev.quikkkk.modules.membership.service.impl;

import com.dev.quikkkk.core.dto.PageResponse;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.utils.PaginationUtils;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.membership.dto.request.CreatePlatformPaymentRequest;
import com.dev.quikkkk.modules.membership.dto.request.MarkPlatformPaymentPaidRequest;
import com.dev.quikkkk.modules.membership.dto.response.PlatformPaymentResponse;
import com.dev.quikkkk.modules.membership.entity.PlatformPayment;
import com.dev.quikkkk.modules.membership.entity.PlatformSubscription;
import com.dev.quikkkk.modules.membership.enums.PlatformPaymentStatus;
import com.dev.quikkkk.modules.membership.enums.PlatformSubscriptionStatus;
import com.dev.quikkkk.modules.membership.repository.IPlatformPaymentRepository;
import com.dev.quikkkk.modules.membership.repository.IPlatformSubscriptionRepository;
import com.dev.quikkkk.modules.membership.service.IPlatformPaymentService;
import com.dev.quikkkk.modules.user.entity.Role;
import com.dev.quikkkk.modules.user.entity.User;
import com.dev.quikkkk.modules.user.repository.IUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static com.dev.quikkkk.core.enums.ErrorCode.PLATFORM_SUBSCRIPTION_INVALID_STATUS;
import static com.dev.quikkkk.core.enums.ErrorCode.PLATFORM_SUBSCRIPTION_NOT_FOUND;
import static com.dev.quikkkk.core.enums.ErrorCode.TRANSACTION_ALREADY_USED;
import static com.dev.quikkkk.core.enums.ErrorCode.USER_NOT_FOUND;

@Service
@RequiredArgsConstructor
public class PlatformPaymentServiceImpl implements IPlatformPaymentService {
    private final IPlatformPaymentRepository paymentRepository;
    private final IPlatformSubscriptionRepository subscriptionRepository;
    private final IUserRepository userRepository;

    @Override
    @Transactional
    public PlatformPaymentResponse createForCurrentUser(CreatePlatformPaymentRequest request) {
        String userId = SecurityUtils.getCurrentUserId();
        PlatformSubscription subscription = subscriptionRepository.findByIdForUpdate(request.subscriptionId())
                .orElseThrow(() -> new BusinessException(PLATFORM_SUBSCRIPTION_NOT_FOUND));

        if (!subscription.getUser().getId().equals(userId)) {
            throw new org.springframework.security.access.AccessDeniedException("Assinatura não pertence ao usuário autenticado.");
        }
        if (subscription.getStatus() == PlatformSubscriptionStatus.CANCELLED) {
            throw new BusinessException(PLATFORM_SUBSCRIPTION_INVALID_STATUS);
        }
        if (paymentRepository.existsBySubscriptionIdAndStatus(subscription.getId(), PlatformPaymentStatus.PENDING)) {
            throw new BusinessException(PLATFORM_SUBSCRIPTION_INVALID_STATUS);
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime periodStart = subscription.getStatus() == PlatformSubscriptionStatus.ACTIVE
                && subscription.getCurrentPeriodEnd() != null
                && subscription.getCurrentPeriodEnd().isAfter(now)
                ? subscription.getCurrentPeriodEnd()
                : now;

        PlatformPayment payment = PlatformPayment.builder()
                .user(subscription.getUser())
                .subscription(subscription)
                .amount(subscription.getMonthlyPrice())
                .currency(subscription.getCurrency())
                .status(PlatformPaymentStatus.PENDING)
                .dueDate(now)
                .billingPeriodStart(periodStart)
                .billingPeriodEnd(periodStart.plusMonths(1))
                .description("Assinatura mensal Team RK")
                .build();

        try {
            return toResponse(paymentRepository.saveAndFlush(payment));
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException(TRANSACTION_ALREADY_USED);
        }
    }

    @Override
    @Transactional
    public PlatformPaymentResponse markPaid(String paymentId, MarkPlatformPaymentPaidRequest request) {
        PlatformPayment payment = paymentRepository.findByIdForUpdate(paymentId)
                .orElseThrow(() -> new BusinessException(PLATFORM_SUBSCRIPTION_NOT_FOUND));

        PlatformSubscription subscription = subscriptionRepository.findByIdForUpdate(payment.getSubscription().getId())
                .orElseThrow(() -> new BusinessException(PLATFORM_SUBSCRIPTION_NOT_FOUND));
        if (!payment.getUser().getId().equals(subscription.getUser().getId())) {
            throw new BusinessException(PLATFORM_SUBSCRIPTION_INVALID_STATUS);
        }
        if (payment.getAmount() == null || payment.getCurrency() != subscription.getCurrency()
                || payment.getAmount().compareTo(subscription.getMonthlyPrice()) != 0) {
            throw new BusinessException(PLATFORM_SUBSCRIPTION_INVALID_STATUS);
        }
        if (!payment.getUser().getId().equals(subscription.getUser().getId())
                || payment.getAmount() == null
                || payment.getCurrency() != subscription.getCurrency()
                || payment.getAmount().compareTo(subscription.getMonthlyPrice()) != 0) {
            throw new BusinessException(PLATFORM_SUBSCRIPTION_INVALID_STATUS);
        }
        if (payment.getStatus() != PlatformPaymentStatus.PENDING) {
            throw new BusinessException(PLATFORM_SUBSCRIPTION_INVALID_STATUS);
        }

        LocalDateTime now = LocalDateTime.now();
        payment.setStatus(PlatformPaymentStatus.PAID);
        payment.setMethod(request.method());
        payment.setPaidAt(now);

        LocalDateTime start = payment.getBillingPeriodStart() == null ? now : payment.getBillingPeriodStart();
        if (subscription.getStatus() == PlatformSubscriptionStatus.ACTIVE
                && subscription.getCurrentPeriodEnd() != null
                && subscription.getCurrentPeriodEnd().isAfter(now)) {
            start = subscription.getCurrentPeriodEnd();
        }
        subscription.setStatus(PlatformSubscriptionStatus.ACTIVE);
        subscription.setCurrentPeriodStart(start);
        subscription.setCurrentPeriodEnd(start.plusMonths(1));
        subscription.setCancelledAt(null);

        if (request.transactionReference() != null && !request.transactionReference().isBlank()) {
            payment.setTransactionReference(request.transactionReference().trim());
        }

        subscriptionRepository.save(subscription);
        return toResponse(paymentRepository.save(payment));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<PlatformPaymentResponse> getMyPayments(int page, int size) {
        Pageable pageable = PaginationUtils.createPageRequest(page, size, "createdDate");
        return PaginationUtils.toPageResponse(
                paymentRepository.findAllByUserIdOrderByCreatedDateDesc(SecurityUtils.getCurrentUserId(), pageable),
                this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<PlatformPaymentResponse> getAll(int page, int size) {
        Pageable pageable = PaginationUtils.createPageRequest(page, size, "createdDate");
        return PaginationUtils.toPageResponse(paymentRepository.findAllByOrderByCreatedDateDesc(pageable), this::toResponse);
    }

    private PlatformPaymentResponse toResponse(PlatformPayment payment) {
        User user = payment.getUser();
        return PlatformPaymentResponse.builder()
                .id(payment.getId())
                .userId(user.getId())
                .userEmail(user.getEmail())
                .subscriptionId(payment.getSubscription().getId())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .status(payment.getStatus())
                .method(payment.getMethod())
                .dueDate(payment.getDueDate())
                .paidAt(payment.getPaidAt())
                .billingPeriodStart(payment.getBillingPeriodStart())
                .billingPeriodEnd(payment.getBillingPeriodEnd())
                .description(payment.getDescription())
                .transactionReference(payment.getTransactionReference())
                .build();
    }
}
