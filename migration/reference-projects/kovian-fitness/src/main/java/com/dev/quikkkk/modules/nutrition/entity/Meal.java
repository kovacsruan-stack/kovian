package com.dev.quikkkk.modules.nutrition.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.nutrition.enums.MealType;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "meals")
public class Meal extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "meal_plan_id", nullable = false) private MealPlan mealPlan;
    @Enumerated(EnumType.STRING) @Column(name = "meal_type", nullable = false) private MealType type;
    @Column(name = "meal_time") private LocalDateTime mealTime;
    @Column(name = "name", length = 200) private String name;
    @Column(name = "description", columnDefinition = "TEXT") private String description;
    @Column(name = "calories") private Integer calories;
    @Embedded private MacroNutrients macros;
    @OneToMany(mappedBy = "meal", cascade = CascadeType.ALL, orphanRemoval = true) private Set<MealFood> foods = new HashSet<>();
    @Column(name = "completed", nullable = false) private boolean completed;

    public Meal(){super();}
    public Meal(MealPlan mealPlan,MealType type,LocalDateTime mealTime,String name,String description,Integer calories,MacroNutrients macros,Set<MealFood> foods,boolean completed){super();this.mealPlan=mealPlan;this.type=type;this.mealTime=mealTime;this.name=name;this.description=description;this.calories=calories;this.macros=macros;this.foods=foods==null?new HashSet<>():foods;this.completed=completed;}
    public MealPlan getMealPlan(){return mealPlan;}public void setMealPlan(MealPlan v){mealPlan=v;}public MealType getType(){return type;}public void setType(MealType v){type=v;}public LocalDateTime getMealTime(){return mealTime;}public void setMealTime(LocalDateTime v){mealTime=v;}public String getName(){return name;}public void setName(String v){name=v;}public String getDescription(){return description;}public void setDescription(String v){description=v;}public Integer getCalories(){return calories;}public void setCalories(Integer v){calories=v;}public MacroNutrients getMacros(){return macros;}public void setMacros(MacroNutrients v){macros=v;}public Set<MealFood> getFoods(){return foods;}public void setFoods(Set<MealFood> v){foods=v;}public boolean isCompleted(){return completed;}public void setCompleted(boolean v){completed=v;}
    public static Builder builder(){return new Builder();}
    public static class Builder{private MealPlan mealPlan;private MealType type;private LocalDateTime mealTime;private String name,description;private Integer calories;private MacroNutrients macros;private Set<MealFood> foods=new HashSet<>();private boolean completed;private String id;private LocalDateTime createdDate,lastModifiedDate;private String createdBy,lastModifiedBy;public Builder mealPlan(MealPlan v){mealPlan=v;return this;}public Builder type(MealType v){type=v;return this;}public Builder mealTime(LocalDateTime v){mealTime=v;return this;}public Builder name(String v){name=v;return this;}public Builder description(String v){description=v;return this;}public Builder calories(Integer v){calories=v;return this;}public Builder macros(MacroNutrients v){macros=v;return this;}public Builder foods(Set<MealFood> v){foods=v;return this;}public Builder completed(boolean v){completed=v;return this;}public Builder id(String v){id=v;return this;}public Builder createdDate(LocalDateTime v){createdDate=v;return this;}public Builder lastModifiedDate(LocalDateTime v){lastModifiedDate=v;return this;}public Builder createdBy(String v){createdBy=v;return this;}public Builder lastModifiedBy(String v){lastModifiedBy=v;return this;}public Meal build(){Meal r=new Meal(mealPlan,type,mealTime,name,description,calories,macros,foods,completed);r.setId(id);r.setCreatedDate(createdDate);r.setLastModifiedDate(lastModifiedDate);r.setCreatedBy(createdBy);r.setLastModifiedBy(lastModifiedBy);return r;}}
}
