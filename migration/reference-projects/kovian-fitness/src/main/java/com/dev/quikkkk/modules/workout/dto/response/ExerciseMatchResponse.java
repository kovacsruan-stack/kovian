package com.dev.quikkkk.modules.workout.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ExerciseMatchResponse {
    private ExerciseResponse exercise;
    private int score;
    private String reason;
}