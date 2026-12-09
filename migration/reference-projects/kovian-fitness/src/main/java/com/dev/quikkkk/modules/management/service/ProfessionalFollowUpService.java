package com.dev.quikkkk.modules.management.service;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.modules.management.entity.*;
import com.dev.quikkkk.modules.management.repository.IProfessionalFollowUpRepository;
import com.dev.quikkkk.modules.user.repository.IClientProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.context.ApplicationEventPublisher;

import java.time.LocalDateTime;

import static com.dev.quikkkk.core.enums.ErrorCode.CLIENT_PROFILE_NOT_FOUND;

@Service
@RequiredArgsConstructor
public class ProfessionalFollowUpService {
    private final IProfessionalFollowUpRepository repository;
    private final IClientProfileRepository clientRepository;
    private final com.dev.quikkkk.modules.management.repository.IProfessionalFollowUpAuditRepository auditRepository;
    private final ProfessionalDomainEventPublisher eventPublisher;

    @Transactional
    public FollowUpResponse create(String clientId, CreateFollowUpRequest request) {
        var client = clientRepository.findWithUserById(clientId)
                .orElseThrow(() -> new BusinessException(CLIENT_PROFILE_NOT_FOUND));
        if (request.idempotencyKey() == null || request.idempotencyKey().isBlank()) {
            throw new IllegalArgumentException("idempotencyKey é obrigatório");
        }
        var existing = repository.findByIdempotencyKey(request.idempotencyKey());
        if (existing.isPresent()) return toResponse(existing.get());

        var item = new ProfessionalFollowUp();
        item.setClient(client);
        item.setTitle(request.title());
        item.setDescription(request.description());
        item.setPriority(request.priority() == null ? FollowUpPriority.MEDIUM : request.priority());
        item.setStatus(FollowUpStatus.OPEN);
        item.setDueDate(request.dueDate());
        item.setAssignedTo(request.assignedTo());
        item.setSourceCode(request.sourceCode());
        item.setSourceReference(request.sourceReference());
        item.setIdempotencyKey(request.idempotencyKey());
        try {
            var saved = repository.saveAndFlush(item);
            audit(saved, "CREATED", null, saved.getStatus(), "Follow-up criado");
            eventPublisher.publishEvent(new ProfessionalDomainEvent("FOLLOW_UP_CREATED", saved.getId(), clientId, saved.getAssignedTo(), null, saved.getSourceCode()));
            return toResponse(saved);
        } catch (DataIntegrityViolationException race) {
            return repository.findByIdempotencyKey(request.idempotencyKey()).map(this::toResponse).orElseThrow(() -> race);
        }
    }

    @Transactional(readOnly = true)
    public Page<FollowUpResponse> list(String clientId, int page, int size) {
        if (!clientRepository.existsById(clientId)) throw new BusinessException(CLIENT_PROFILE_NOT_FOUND);
        int safeSize = Math.max(1, Math.min(size, 100));
        return repository.findByClientId(clientId, PageRequest.of(Math.max(0, page), safeSize))
                .map(this::toResponse);
    }

    @Transactional
    public FollowUpResponse updateStatus(String clientId, String id, FollowUpStatus status) {
        var item = repository.findByIdForUpdate(id).orElseThrow(() -> new IllegalArgumentException("Follow-up não encontrado"));
        if (!clientId.equals(item.getClient().getId())) throw new IllegalArgumentException("Follow-up não pertence ao aluno");
        if (item.getStatus() == FollowUpStatus.COMPLETED || item.getStatus() == FollowUpStatus.CANCELLED) {
            throw new IllegalStateException("Follow-up já encerrado");
        }
        var previous = item.getStatus();
        item.setStatus(status);
        if (status == FollowUpStatus.COMPLETED) item.setCompletedDate(LocalDateTime.now());
        audit(item, "STATUS_CHANGED", previous, status, "Status atualizado pelo profissional");
        eventPublisher.publishEvent(new ProfessionalDomainEvent(status == FollowUpStatus.COMPLETED ? "FOLLOW_UP_COMPLETED" : "FOLLOW_UP_STATUS_CHANGED", item.getId(), clientId, item.getAssignedTo(), null, item.getSourceCode()));
        return toResponse(item);
    }

    private void audit(ProfessionalFollowUp item, String action, FollowUpStatus from, FollowUpStatus to, String detail) {
        var audit = new ProfessionalFollowUpAudit();
        audit.setFollowUp(item); audit.setAction(action); audit.setFromStatus(from == null ? null : from.name());
        audit.setToStatus(to == null ? null : to.name()); audit.setDetail(detail); auditRepository.save(audit);
    }

    private FollowUpResponse toResponse(ProfessionalFollowUp f) {
        return new FollowUpResponse(f.getId(), f.getClient().getId(), f.getTitle(), f.getDescription(),
                f.getStatus().name(), f.getPriority().name(), f.getDueDate(), f.getCompletedDate(),
                f.getAssignedTo(), f.getSourceCode(), f.getSourceReference(), f.getIdempotencyKey(),
                f.getCreatedDate(), f.getLastModifiedDate());
    }

    public record CreateFollowUpRequest(String title, String description, FollowUpPriority priority,
                                        LocalDateTime dueDate, String assignedTo, String sourceCode,
                                        String sourceReference, String idempotencyKey) {}
    public record FollowUpResponse(String id, String clientId, String title, String description,
                                   String status, String priority, LocalDateTime dueDate, LocalDateTime completedDate,
                                   String assignedTo, String sourceCode, String sourceReference, String idempotencyKey,
                                   LocalDateTime createdDate, LocalDateTime lastModifiedDate) {}
}
