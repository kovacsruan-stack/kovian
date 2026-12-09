package com.dev.quikkkk.modules.management.service;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.modules.management.entity.ContractTemplate;
import com.dev.quikkkk.modules.management.repository.IContractTemplateRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static com.dev.quikkkk.core.enums.ErrorCode.CONTRACT_NOT_FOUND;

@Service
@RequiredArgsConstructor
public class ContractTemplateService {
    private final IContractTemplateRepository repository;

    @Transactional(readOnly = true)
    public List<ContractTemplateResponse> getAll() {
        return repository.findAllByOrderByNameAsc().stream().map(this::toResponse).toList();
    }

    @Transactional
    public ContractTemplateResponse create(CreateContractTemplateRequest request) {
        ContractTemplate saved = repository.save(ContractTemplate.builder()
                .name(request.name().trim())
                .content(request.content().trim())
                .version(request.version().trim())
                .active(true)
                .build());
        return toResponse(saved);
    }

    @Transactional
    public ContractTemplateResponse update(String id, CreateContractTemplateRequest request) {
        ContractTemplate template = find(id);
        template.setName(request.name().trim());
        template.setContent(request.content().trim());
        template.setVersion(request.version().trim());
        return toResponse(repository.save(template));
    }

    @Transactional
    public ContractTemplateResponse setActive(String id, boolean active) {
        ContractTemplate template = find(id);
        template.setActive(active);
        return toResponse(repository.save(template));
    }

    private ContractTemplate find(String id) {
        return repository.findById(id).orElseThrow(() -> new BusinessException(CONTRACT_NOT_FOUND));
    }

    private ContractTemplateResponse toResponse(ContractTemplate template) {
        return new ContractTemplateResponse(template.getId(), template.getName(), template.getContent(),
                template.getVersion(), template.isActive());
    }

    public record CreateContractTemplateRequest(String name, String content, String version) {}
    public record ContractTemplateResponse(String id, String name, String content, String version, boolean active) {}
}
