package com.dev.quikkkk.modules.assessment.service;

import com.dev.quikkkk.core.dto.PageResponse;
import com.dev.quikkkk.modules.assessment.dto.FitnessAssessmentDto;
import com.dev.quikkkk.modules.assessment.dto.FitnessAssessmentComparisonResponse;

public interface FitnessAssessmentService {
    PageResponse<FitnessAssessmentDto> list(String clientId, int page, int size);
    FitnessAssessmentDto latest(String clientId);
    FitnessAssessmentDto create(FitnessAssessmentDto.Request request);
    FitnessAssessmentComparisonResponse compare(String clientId);
}
