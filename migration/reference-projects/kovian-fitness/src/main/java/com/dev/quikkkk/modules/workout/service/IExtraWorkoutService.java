package com.dev.quikkkk.modules.workout.service;

import com.dev.quikkkk.core.dto.PageResponse;
import com.dev.quikkkk.modules.workout.dto.ExtraWorkoutDto;

public interface IExtraWorkoutService { PageResponse<ExtraWorkoutDto> listForClient(String clientId,int page,int size); PageResponse<ExtraWorkoutDto> listForTrainer(int page,int size); ExtraWorkoutDto create(ExtraWorkoutDto.Request request); }
