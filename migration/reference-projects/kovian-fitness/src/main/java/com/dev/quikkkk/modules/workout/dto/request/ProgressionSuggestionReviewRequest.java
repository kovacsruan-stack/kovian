package com.dev.quikkkk.modules.workout.dto.request;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ProgressionSuggestionReviewRequest {
    private boolean approve;

    @Size(max = 1000, message = "VALIDATION.PROGRESSION.REVIEW_NOTE.MAX")
    private String note;
}
