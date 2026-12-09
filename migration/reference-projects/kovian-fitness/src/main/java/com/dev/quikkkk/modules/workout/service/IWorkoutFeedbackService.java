package com.dev.quikkkk.modules.workout.service;

import com.dev.quikkkk.core.dto.PageResponse;
import com.dev.quikkkk.modules.workout.dto.WorkoutFeedbackDto;

public interface IWorkoutFeedbackService { WorkoutFeedbackDto create(WorkoutFeedbackDto.Request request); PageResponse<WorkoutFeedbackDto> list(String clientId,int page,int size); }
