package com.dev.quikkkk.modules.nutrition.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.AttributeOverrides;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "meal_plans", indexes = {
        @Index(name = "idx_meal_plan_client", columnList = "client_id"),
        @Index(name = "idx_meal_plan_date", columnList = "plan_date DESC")
})
public class MealPlan extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "client_id", nullable = false) private ClientProfile client;
    @Column(name = "plan_date", nullable = false) private LocalDate planDate;
    @Column(name = "total_calories") private Integer totalCalories;
    @Column(name = "target_calories") private Integer targetCalories;
    @Embedded private MacroNutrients macros;
    @Embedded @AttributeOverrides({
            @AttributeOverride(name = "protein", column = @Column(name = "target_protein")),
            @AttributeOverride(name = "carbs", column = @Column(name = "target_carbs")),
            @AttributeOverride(name = "fats", column = @Column(name = "target_fats")),
            @AttributeOverride(name = "fiber", column = @Column(name = "target_fiber")),
            @AttributeOverride(name = "sugar", column = @Column(name = "target_sugar"))
    }) private MacroNutrients targetMacros;
    @OneToMany(mappedBy = "mealPlan", cascade = CascadeType.ALL, orphanRemoval = true) private Set<Meal> meals = new HashSet<>();
    @Column(name = "notes", columnDefinition = "TEXT") private String notes;

    public MealPlan(){super();}
    public MealPlan(ClientProfile client, LocalDate planDate, Integer totalCalories, Integer targetCalories, MacroNutrients macros, MacroNutrients targetMacros, Set<Meal> meals, String notes){super();this.client=client;this.planDate=planDate;this.totalCalories=totalCalories;this.targetCalories=targetCalories;this.macros=macros;this.targetMacros=targetMacros;this.meals=meals==null?new HashSet<>():meals;this.notes=notes;}
    public ClientProfile getClient(){return client;} public void setClient(ClientProfile v){client=v;}
    public LocalDate getPlanDate(){return planDate;} public void setPlanDate(LocalDate v){planDate=v;}
    public Integer getTotalCalories(){return totalCalories;} public void setTotalCalories(Integer v){totalCalories=v;}
    public Integer getTargetCalories(){return targetCalories;} public void setTargetCalories(Integer v){targetCalories=v;}
    public MacroNutrients getMacros(){return macros;} public void setMacros(MacroNutrients v){macros=v;}
    public MacroNutrients getTargetMacros(){return targetMacros;} public void setTargetMacros(MacroNutrients v){targetMacros=v;}
    public Set<Meal> getMeals(){return meals;} public void setMeals(Set<Meal> v){meals=v;}
    public String getNotes(){return notes;} public void setNotes(String v){notes=v;}
    public static Builder builder(){return new Builder();}
    public static class Builder{
        private ClientProfile client;private LocalDate planDate;private Integer totalCalories,targetCalories;private MacroNutrients macros,targetMacros;private Set<Meal> meals=new HashSet<>();private String notes;private String id;private LocalDateTime createdDate,lastModifiedDate;private String createdBy,lastModifiedBy;
        public Builder client(ClientProfile v){client=v;return this;}public Builder planDate(LocalDate v){planDate=v;return this;}public Builder totalCalories(Integer v){totalCalories=v;return this;}public Builder targetCalories(Integer v){targetCalories=v;return this;}public Builder macros(MacroNutrients v){macros=v;return this;}public Builder targetMacros(MacroNutrients v){targetMacros=v;return this;}public Builder meals(Set<Meal> v){meals=v;return this;}public Builder notes(String v){notes=v;return this;}public Builder id(String v){id=v;return this;}public Builder createdDate(LocalDateTime v){createdDate=v;return this;}public Builder lastModifiedDate(LocalDateTime v){lastModifiedDate=v;return this;}public Builder createdBy(String v){createdBy=v;return this;}public Builder lastModifiedBy(String v){lastModifiedBy=v;return this;}
        public MealPlan build(){MealPlan r=new MealPlan(client,planDate,totalCalories,targetCalories,macros,targetMacros,meals,notes);r.setId(id);r.setCreatedDate(createdDate);r.setLastModifiedDate(lastModifiedDate);r.setCreatedBy(createdBy);r.setLastModifiedBy(lastModifiedBy);return r;}
    }
}
