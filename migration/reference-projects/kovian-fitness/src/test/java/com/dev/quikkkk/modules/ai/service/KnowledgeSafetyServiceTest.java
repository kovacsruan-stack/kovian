package com.dev.quikkkk.modules.ai.service;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

class KnowledgeSafetyServiceTest {

    @Test
    void allowsGenerationWhenNoMatchingRulesExist() {
        NamedParameterJdbcTemplate jdbc = Mockito.mock(NamedParameterJdbcTemplate.class);
        KnowledgeSafetyService service = new KnowledgeSafetyService(jdbc);

        when(jdbc.query(any(String.class), any(org.springframework.jdbc.core.namedparam.MapSqlParameterSource.class), any(org.springframework.jdbc.core.RowMapper.class)))
                .thenReturn(List.of());

        KnowledgeSafetyService.SafetyDecision decision =
                service.decideForWorkoutGeneration("general fitness", "ADULT", 30);

        assertThat(decision.blockGeneration()).isFalse();
        assertThat(decision.referralRequired()).isFalse();
        assertThat(decision.criticalOrStop()).isFalse();
        assertThat(decision.auditContext()).isEqualTo("AI_SAFETY_DECISION; rules=none");
    }

    @Test
    void blocksGenerationForCriticalOrReferralRules() {
        NamedParameterJdbcTemplate jdbc = Mockito.mock(NamedParameterJdbcTemplate.class);
        KnowledgeSafetyService service = new KnowledgeSafetyService(jdbc);

        Map<String, Object> rule = new LinkedHashMap<>();
        rule.put("id", "rule-1");
        rule.put("condition", "acute symptom");
        rule.put("populationType", "MULTI_POPULATION");
        rule.put("ruleType", "STOP_AND_REVIEW");
        rule.put("severity", "CRITICAL");
        rule.put("rule", "Interromper geração prescritiva.");
        rule.put("action", "Encaminhar para avaliação adequada.");
        rule.put("referralRequired", true);

        when(jdbc.query(any(String.class), any(org.springframework.jdbc.core.namedparam.MapSqlParameterSource.class), any(org.springframework.jdbc.core.RowMapper.class)))
                .thenReturn(List.of(rule));

        KnowledgeSafetyService.SafetyDecision decision =
                service.decideForWorkoutGeneration("acute symptom", "ADULT", 30);

        assertThat(decision.blockGeneration()).isTrue();
        assertThat(decision.referralRequired()).isTrue();
        assertThat(decision.criticalOrStop()).isTrue();
        assertThat(decision.message()).contains("bloqueada");
        assertThat(decision.auditContext())
                .contains("rule-1:CRITICAL:STOP_AND_REVIEW:referral=true");
    }
}
