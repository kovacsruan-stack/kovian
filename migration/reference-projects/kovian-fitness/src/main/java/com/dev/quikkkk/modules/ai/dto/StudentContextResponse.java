package com.dev.quikkkk.modules.ai.dto;

import java.util.Map;

public record StudentContextResponse(
        String clientId,
        Map<String,Object> context,
        boolean humanReviewRequired) {}