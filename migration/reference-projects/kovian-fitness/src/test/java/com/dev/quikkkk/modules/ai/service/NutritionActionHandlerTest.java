package com.dev.quikkkk.modules.ai.service;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import java.util.Map;
import static org.assertj.core.api.Assertions.*;
class NutritionActionHandlerTest {
 @Test void rejectsIncompletePayloadBeforeDatabaseCall(){var h=new NutritionActionHandler((NamedParameterJdbcTemplate)null);assertThatThrownBy(()->h.preview(null,"client",Map.of("mealFoodId","x"))).isInstanceOf(RuntimeException.class);}
 @Test void supportsOnlyNutritionSubstitution(){var h=new NutritionActionHandler(null);assertThat(h.supports("APPLY_NUTRITION_FOOD_SUBSTITUTION")).isTrue();assertThat(h.supports("APPLY_WORKOUT_EXERCISE_SUBSTITUTION")).isFalse();}
}