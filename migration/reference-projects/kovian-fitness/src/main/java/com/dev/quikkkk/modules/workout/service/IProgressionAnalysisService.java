package com.dev.quikkkk.modules.workout.service;

import com.dev.quikkkk.modules.workout.dto.request.ProgressionAnalysisRequest;
import com.dev.quikkkk.modules.workout.dto.response.ProgressionAnalysisResponse;

public interface IProgressionAnalysisService {
    ProgressionAnalysisResponse analyze(ProgressionAnalysisRequest request);
}
