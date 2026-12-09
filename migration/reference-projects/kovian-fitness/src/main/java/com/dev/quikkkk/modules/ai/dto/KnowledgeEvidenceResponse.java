package com.dev.quikkkk.modules.ai.dto;

import java.util.List;
import java.util.Map;

public record KnowledgeEvidenceResponse(
        List<Map<String,Object>> evidence,
        List<Map<String,Object>> safetyRules,
        boolean humanReviewRequired,
        boolean referralRequired) {}