package com.dev.quikkkk.modules.user.mapper;

import com.dev.quikkkk.modules.user.dto.request.CreateSpecializationRequest;
import com.dev.quikkkk.modules.user.dto.request.UpdateSpecializationRequest;
import com.dev.quikkkk.modules.user.dto.response.SpecializationResponse;
import com.dev.quikkkk.modules.user.entity.Specialization;
import org.springframework.stereotype.Service;

@Service
public class SpecializationMapper {
    public Specialization toEntity(CreateSpecializationRequest request) {
        return Specialization.builder()
                .name(request.getName().trim())
                .description(request.getDescription().trim())
                .active(true)
                .build();
    }

    public SpecializationResponse toResponse(Specialization specialization) {
        return SpecializationResponse.builder()
                .id(specialization.getId())
                .name(specialization.getName())
                .description(specialization.getDescription())
                .build();
    }

    public void update(Specialization specialization, UpdateSpecializationRequest request) {
        if (request.getName() != null) specialization.setName(request.getName().trim());
        if (request.getDescription() != null) specialization.setDescription(request.getDescription().trim());
    }
}
