package com.dev.quikkkk.modules.membership.service;

import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.membership.dto.request.CreateAdminPaymentRequest;
import com.dev.quikkkk.modules.membership.dto.request.UpsertFinancialSettingsRequest;
import com.dev.quikkkk.modules.membership.dto.response.FinancialPaymentResponse;
import com.dev.quikkkk.modules.membership.dto.response.FinancialSettingsResponse;
import com.dev.quikkkk.modules.membership.entity.FinancialSettings;
import com.dev.quikkkk.modules.membership.entity.Membership;
import com.dev.quikkkk.modules.membership.entity.Payment;
import com.dev.quikkkk.modules.membership.enums.PaymentStatus;
import com.dev.quikkkk.modules.membership.repository.IFinancialSettingsRepository;
import com.dev.quikkkk.modules.membership.repository.IMembershipRepository;
import com.dev.quikkkk.modules.membership.repository.IPaymentRepository;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import com.dev.quikkkk.modules.user.entity.TrainerProfile;
import com.dev.quikkkk.modules.user.repository.IClientProfileRepository;
import com.dev.quikkkk.modules.user.repository.ITrainerProfileRepository;
import com.dev.quikkkk.modules.user.service.TrainerClientAccessPolicy;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class FinancialManagementService {
    private final IPaymentRepository paymentRepository;
    private final IClientProfileRepository clientRepository;
    private final IMembershipRepository membershipRepository;
    private final ITrainerProfileRepository trainerRepository;
    private final IFinancialSettingsRepository settingsRepository;
    private final TrainerClientAccessPolicy trainerClientAccessPolicy;
    private final IMembershipService membershipService;

    @Transactional
    public FinancialPaymentResponse createPayment(CreateAdminPaymentRequest request) {
        String currentUserId = SecurityUtils.getCurrentUserId();
        ClientProfile client = clientRepository.findById(request.getClientId())
                .orElseThrow(() -> new AccessDeniedException("Client not found"));
        assertFinancialAccess(client.getId());

        Membership membership = request.getMembershipId() == null || request.getMembershipId().isBlank()
                ? null
                : membershipRepository.findByIdForUpdate(request.getMembershipId())
                    .orElseThrow(() -> new AccessDeniedException("Membership not found"));
        if (membership != null && !membership.getClient().getId().equals(client.getId())) {
            throw new AccessDeniedException("Membership does not belong to client");
        }
        validateMembershipPaymentAmount(membership, request.getAmount());

        Payment payment = Payment.builder()
                .client(client).membership(membership).amount(request.getAmount())
                .currency(request.getCurrency()).method(request.getMethod())
                .status(request.isPaid() ? PaymentStatus.PAID : PaymentStatus.PENDING)
                .paymentDate(request.getDueDate() != null ? request.getDueDate() : LocalDateTime.now())
                .dueDate(request.getDueDate()).paidAt(request.isPaid() ? LocalDateTime.now() : null)
                .description(normalize(request.getDescription()))
                .transactionHash(normalize(request.getTransactionHash()))
                .createdBy(currentUserId).build();
        Payment saved = paymentRepository.save(payment);
        if (saved.getStatus() == PaymentStatus.PAID && membership != null) {
            membershipService.processSuccessfulPayment(membership.getId(), saved);
        }
        return toResponse(saved);
    }

    @Transactional
    public FinancialPaymentResponse settle(String paymentId) {
        Payment payment = paymentRepository.findByIdForUpdate(paymentId)
                .orElseThrow(() -> new AccessDeniedException("Payment not found"));
        assertFinancialAccess(payment.getClient().getId());
        if (payment.getStatus() == PaymentStatus.PAID) return toResponse(payment);
        payment.setStatus(PaymentStatus.PAID);
        payment.setPaidAt(LocalDateTime.now());
        payment.setLastModifiedBy(SecurityUtils.getCurrentUserId());
        Payment saved = paymentRepository.save(payment);
        if (saved.getMembership() != null) {
            membershipService.processSuccessfulPayment(saved.getMembership().getId(), saved);
        }
        return toResponse(saved);
    }

    public Page<FinancialPaymentResponse> list(PaymentStatus status, String clientId, int page, int size) {
        if (SecurityUtils.isAdmin()) {
            return paymentRepository.findFinancialPayments(status, clientId,
                    PageRequest.of(page, size, sort())).map(this::toResponse);
        }
        TrainerProfile trainer = currentTrainerOrNull();
        if (trainer == null) throw new AccessDeniedException("Trainer profile not found");
        if (clientId != null && !clientId.isBlank()) assertFinancialAccess(clientId);
        return paymentRepository.findFinancialPaymentsForTrainer(status, clientId, trainer.getId(),
                PageRequest.of(page, size, sort())).map(this::toResponse);
    }

    @Transactional
    public FinancialSettingsResponse upsertSettings(UpsertFinancialSettingsRequest request) {
        TrainerProfile trainer = currentTrainerOrNull();
        if (trainer == null) throw new AccessDeniedException("Trainer profile not found");
        trainer = trainerRepository.findByIdForUpdate(trainer.getId())
                .orElseThrow(() -> new AccessDeniedException("Trainer profile not found"));
        final TrainerProfile lockedTrainer = trainer;
        FinancialSettings settings = settingsRepository.findByTrainerIdForUpdate(lockedTrainer.getId())
                .orElseGet(() -> FinancialSettings.builder().trainer(lockedTrainer).defaultCurrency("BRL")
                        .createdBy(lockedTrainer.getId()).build());
        settings.setPixKey(normalize(request.getPixKey()));
        settings.setPixHolderName(normalize(request.getPixHolderName()));
        settings.setBankName(normalize(request.getBankName()));
        settings.setBankHolderName(normalize(request.getBankHolderName()));
        settings.setIban(normalize(request.getIban()));
        settings.setBicSwift(normalize(request.getBicSwift()));
        settings.setBankInstructions(normalize(request.getBankInstructions()));
        settings.setDefaultCurrency(request.getDefaultCurrency() == null || request.getDefaultCurrency().isBlank()
                ? "BRL" : request.getDefaultCurrency().trim().toUpperCase());
        return toResponse(settingsRepository.save(settings));
    }

    public FinancialSettingsResponse getSettings() {
        TrainerProfile trainer = currentTrainerOrNull();
        if (trainer == null) throw new AccessDeniedException("Trainer profile not found");
        return settingsRepository.findByTrainerId(trainer.getId()).map(this::toResponse)
                .orElseGet(() -> FinancialSettingsResponse.builder().trainerId(trainer.getId()).defaultCurrency("BRL").build());
    }

    private TrainerProfile currentTrainerOrNull() {
        if (!SecurityUtils.isTrainer()) return null;
        return trainerRepository.findTrainerProfileByUserId(SecurityUtils.getCurrentUserId()).orElse(null);
    }

    private void assertFinancialAccess(String clientId) {
        if (SecurityUtils.isAdmin()) return;
        if (!SecurityUtils.isTrainer() || !trainerClientAccessPolicy.hasOperationalAccess(SecurityUtils.getCurrentUserId(), clientId)) {
            throw new AccessDeniedException("Trainer has no operational access to client");
        }
    }

    private void validateMembershipPaymentAmount(Membership membership, java.math.BigDecimal amount) {
        if (membership == null || membership.getPlan() == null || membership.getPlan().getPrice() == null) {
            return;
        }
        if (membership.getPlan().getPrice().compareTo(amount) != 0) {
            throw new IllegalArgumentException("O valor do pagamento deve corresponder ao valor do plano.");
        }
    }

    private static Sort sort() {
        return Sort.by(Sort.Direction.ASC, "dueDate").and(Sort.by(Sort.Direction.DESC, "paymentDate"));
    }

    private FinancialPaymentResponse toResponse(Payment p) {
        String name = p.getClient().getFirstname() + " " + p.getClient().getLastname();
        return FinancialPaymentResponse.builder().id(p.getId()).clientId(p.getClient().getId())
                .clientName(name.trim()).membershipId(p.getMembership() == null ? null : p.getMembership().getId())
                .amount(p.getAmount()).currency(p.getCurrency()).method(p.getMethod()).status(p.getStatus())
                .dueDate(p.getDueDate()).paymentDate(p.getPaymentDate()).paidAt(p.getPaidAt())
                .description(p.getDescription()).build();
    }

    private FinancialSettingsResponse toResponse(FinancialSettings s) {
        return FinancialSettingsResponse.builder().id(s.getId()).trainerId(s.getTrainer().getId())
                .pixKey(s.getPixKey()).pixHolderName(s.getPixHolderName()).bankName(s.getBankName())
                .bankHolderName(s.getBankHolderName()).iban(s.getIban()).bicSwift(s.getBicSwift())
                .bankInstructions(s.getBankInstructions()).defaultCurrency(s.getDefaultCurrency()).build();
    }

    private static String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
