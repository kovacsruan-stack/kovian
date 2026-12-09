package com.dev.quikkkk.modules.nutrition.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.AttributeOverrides;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "meal_foods")
public class MealFood extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "meal_id", nullable = false) private Meal meal;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "food_id", nullable = false) private Food food;
    @Column(name = "servings", nullable = false) private Double servings;
    @Column(name = "total_calories") private Integer totalCalories;
    @Embedded @AttributeOverrides({
            @AttributeOverride(name = "protein", column = @Column(name = "total_protein")),
            @AttributeOverride(name = "carbs", column = @Column(name = "total_carbs")),
            @AttributeOverride(name = "fats", column = @Column(name = "total_fats")),
            @AttributeOverride(name = "fiber", column = @Column(name = "total_fiber")),
            @AttributeOverride(name = "sugar", column = @Column(name = "total_sugar"))
    }) private MacroNutrients totalMacros;
    public MealFood(){super();}
    public MealFood(Meal meal,Food food,Double servings,Integer totalCalories,MacroNutrients totalMacros){super();this.meal=meal;this.food=food;this.servings=servings;this.totalCalories=totalCalories;this.totalMacros=totalMacros;}
    public Meal getMeal(){return meal;}public void setMeal(Meal v){meal=v;}public Food getFood(){return food;}public void setFood(Food v){food=v;}public Double getServings(){return servings;}public void setServings(Double v){servings=v;}public Integer getTotalCalories(){return totalCalories;}public void setTotalCalories(Integer v){totalCalories=v;}public MacroNutrients getTotalMacros(){return totalMacros;}public void setTotalMacros(MacroNutrients v){totalMacros=v;}
    public static Builder builder(){return new Builder();}
    public static class Builder{private Meal meal;private Food food;private Double servings;private Integer totalCalories;private MacroNutrients totalMacros;private String id;private LocalDateTime createdDate,lastModifiedDate;private String createdBy,lastModifiedBy;public Builder meal(Meal v){meal=v;return this;}public Builder food(Food v){food=v;return this;}public Builder servings(Double v){servings=v;return this;}public Builder totalCalories(Integer v){totalCalories=v;return this;}public Builder totalMacros(MacroNutrients v){totalMacros=v;return this;}public Builder id(String v){id=v;return this;}public Builder createdDate(LocalDateTime v){createdDate=v;return this;}public Builder lastModifiedDate(LocalDateTime v){lastModifiedDate=v;return this;}public Builder createdBy(String v){createdBy=v;return this;}public Builder lastModifiedBy(String v){lastModifiedBy=v;return this;}public MealFood build(){MealFood r=new MealFood(meal,food,servings,totalCalories,totalMacros);r.setId(id);r.setCreatedDate(createdDate);r.setLastModifiedDate(lastModifiedDate);r.setCreatedBy(createdBy);r.setLastModifiedBy(lastModifiedBy);return r;}}
}
