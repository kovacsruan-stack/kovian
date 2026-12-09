package com.dev.quikkkk.modules.ai.service;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
class DomainActionHandlerContractTest {
 @Test void handlersExposeOnlyTypedActions(){
  DomainActionHandler workout=new WorkoutActionHandler(null);
  DomainActionHandler nutrition=new NutritionActionHandler(null);
  assertThat(workout.supports("APPLY_WORKOUT_EXERCISE_SUBSTITUTION")).isTrue();
  assertThat(workout.supports("RUN_SQL")).isFalse();
  assertThat(nutrition.supports("APPLY_NUTRITION_FOOD_SUBSTITUTION")).isTrue();
  assertThat(nutrition.supports("EXECUTE_TEXT")).isFalse();
 }
 @Test void handlersRejectMissingPayloadWithoutDatabaseAccess(){
  DomainActionHandler workout=new WorkoutActionHandler(null);
  assertThatThrownBy(()->workout.preview(null,"client",Map.of())).isInstanceOf(RuntimeException.class);
  DomainActionHandler nutrition=new NutritionActionHandler(null);
  assertThatThrownBy(()->nutrition.preview(null,"client",Map.of())).isInstanceOf(RuntimeException.class);
 }
}