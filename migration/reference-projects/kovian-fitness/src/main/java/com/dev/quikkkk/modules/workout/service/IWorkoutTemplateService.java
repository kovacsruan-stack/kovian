package com.dev.quikkkk.modules.workout.service;

import com.dev.quikkkk.core.dto.PageResponse;
import com.dev.quikkkk.modules.workout.dto.request.WorkoutTemplateNameRequest;
import com.dev.quikkkk.modules.workout.dto.response.WorkoutPlanResponse;

public interface IWorkoutTemplateService {
    PageResponse<WorkoutPlanResponse> getMyTemplates(int page, int size);

    WorkoutPlanResponse saveAsTemplate(String workoutPlanId, WorkoutTemplateNameRequest request);

    WorkoutPlanResponse instantiateTemplate(String templateId, WorkoutTemplateNameRequest request);

    void archiveTemplate(String templateId);
}
