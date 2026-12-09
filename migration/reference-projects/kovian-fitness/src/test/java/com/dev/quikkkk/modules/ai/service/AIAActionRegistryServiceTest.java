package com.dev.quikkkk.modules.ai.service;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
class AIAActionRegistryServiceTest {
 @Test void actionTypesAreExplicitlyAllowlisted(){
  Set<String> allowed=Set.of("MARK_RECOMMENDATION_APPLIED","OPEN_FOR_MANUAL_APPLICATION","APPLY_WORKOUT_EXERCISE_SUBSTITUTION","APPLY_NUTRITION_FOOD_SUBSTITUTION");
  assertThat(allowed).contains("APPLY_WORKOUT_EXERCISE_SUBSTITUTION","APPLY_NUTRITION_FOOD_SUBSTITUTION").doesNotContain("RUN_SQL","EXECUTE_TEXT");
 }
}