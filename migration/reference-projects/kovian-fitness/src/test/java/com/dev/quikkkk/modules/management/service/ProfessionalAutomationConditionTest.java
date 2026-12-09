package com.dev.quikkkk.modules.management.service;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
class ProfessionalAutomationConditionTest {
 @Test void acceptsKnownConditions(){assertThat(ProfessionalAutomationCondition.known("LOW_ADHERENCE")).isTrue();assertThat(ProfessionalAutomationCondition.known("GOAL_AT_RISK")).isTrue();}
 @Test void rejectsUnknownConditions(){assertThat(ProfessionalAutomationCondition.known("UNKNOWN")).isFalse();}
}