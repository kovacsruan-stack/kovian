package com.dev.quikkkk.modules.workout.service;

import com.dev.quikkkk.modules.workout.dto.response.ReplacementCreditResponse;

import java.util.List;

public interface IReplacementCreditService {
    List<ReplacementCreditResponse> getMyCredits();

    ReplacementCreditResponse useCredit(String creditId, String targetSessionId);

    void grantCredit(String clientId, String sourceSessionId, String reason);
}
