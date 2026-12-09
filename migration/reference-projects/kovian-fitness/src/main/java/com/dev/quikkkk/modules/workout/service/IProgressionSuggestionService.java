package com.dev.quikkkk.modules.workout.service;

import com.dev.quikkkk.modules.workout.dto.request.ProgressionAnalysisRequest;
import com.dev.quikkkk.modules.workout.dto.request.ProgressionSuggestionReviewRequest;
import com.dev.quikkkk.modules.workout.dto.response.ProgressionAnalysisResponse;
import com.dev.quikkkk.modules.workout.dto.response.ProgressionSuggestionResponse;

import java.util.List;

public interface IProgressionSuggestionService {
    ProgressionSuggestionResponse analyzeAndCreate(ProgressionAnalysisRequest request);
    List<ProgressionSuggestionResponse> listByAssignment(String assignmentId);
    ProgressionSuggestionResponse review(String suggestionId, ProgressionSuggestionReviewRequest request);
    ProgressionSuggestionResponse apply(String suggestionId);
}
