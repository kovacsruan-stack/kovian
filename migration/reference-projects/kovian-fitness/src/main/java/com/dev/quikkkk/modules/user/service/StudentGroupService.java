package com.dev.quikkkk.modules.user.service;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.modules.user.entity.StudentGroup;
import com.dev.quikkkk.modules.user.repository.IStudentGroupRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static com.dev.quikkkk.core.enums.ErrorCode.VALIDATION_ERROR;

@Service
@RequiredArgsConstructor
public class StudentGroupService {
    private final IStudentGroupRepository repository;

    @Transactional(readOnly = true)
    public List<StudentGroupResponse> getAll() {
        return repository.findAllByOrderByNameAsc().stream().map(this::toResponse).toList();
    }

    @Transactional
    public CreateResult create(CreateStudentGroupRequest request) {
        String name = normalizeName(request.name());
        if (repository.existsByNameIgnoreCase(name)) {
            return new CreateResult(null, true);
        }

        String description = request.description() == null ? null : request.description().trim();
        StudentGroup group = repository.save(StudentGroup.builder()
                .name(name)
                .description(description)
                .active(true)
                .build());
        return new CreateResult(toResponse(group), false);
    }

    @Transactional
    public StudentGroupResponse setActive(String id, boolean active) {
        StudentGroup group = repository.findById(id)
                .orElseThrow(() -> new BusinessException(VALIDATION_ERROR));
        group.setActive(active);
        return toResponse(repository.save(group));
    }

    private StudentGroupResponse toResponse(StudentGroup group) { return new StudentGroupResponse(group.getId(), group.getName(), group.getDescription(), group.isActive()); }

    private String normalizeName(String value) {
        if (value == null || value.isBlank()) throw new BusinessException(VALIDATION_ERROR);
        String normalized = value.trim().replaceAll("\s+", " ");
        if (normalized.length() > 100) throw new BusinessException(VALIDATION_ERROR);
        return normalized;
    }

    public record CreateStudentGroupRequest(
            @jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Size(max = 100) String name,
            @jakarta.validation.constraints.Size(max = 255) String description
    ) {}

    public record StudentGroupResponse(String id, String name, String description, boolean active) {}
    public record CreateResult(StudentGroupResponse response, boolean conflict) {}
}