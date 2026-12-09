package com.dev.quikkkk.modules.ai.service;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import java.util.Map;
import static org.assertj.core.api.Assertions.*;
class WorkoutActionHandlerTest {
 @Test void rejectsIncompletePayloadBeforeDatabaseCall(){var h=new WorkoutActionHandler((NamedParameterJdbcTemplate)null);assertThatThrownBy(()->h.preview(null,"client",Map.of("workoutPlanExerciseId","x"))).isInstanceOf(RuntimeException.class);}
 @Test void supportsOnlyWorkoutSubstitution(){var h=new WorkoutActionHandler(null);assertThat(h.supports("APPLY_WORKOUT_EXERCISE_SUBSTITUTION")).isTrue();assertThat(h.supports("APPLY_NUTRITION_FOOD_SUBSTITUTION")).isFalse();}
}