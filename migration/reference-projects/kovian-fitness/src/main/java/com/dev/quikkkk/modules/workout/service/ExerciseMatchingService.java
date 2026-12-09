package com.dev.quikkkk.modules.workout.service;

import com.dev.quikkkk.modules.workout.dto.response.ExerciseMatchResponse;

import java.util.List;

public interface ExerciseMatchingService {
    List<ExerciseMatchResponse> findMatches(String name, String muscle, String equipment, int limit);
}