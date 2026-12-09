package com.dev.quikkkk.modules.workout.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ExerciseCatalogImportResponse {
    private String source;
    private int discovered;
    private int imported;
    private int updated;
    private int skipped;
    private int rejected;
    private String message;
}