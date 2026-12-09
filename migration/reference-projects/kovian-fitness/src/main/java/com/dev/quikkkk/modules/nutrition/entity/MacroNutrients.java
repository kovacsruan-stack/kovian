package com.dev.quikkkk.modules.nutrition.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public class MacroNutrients {
    @Column(name = "protein") private Double protein;
    @Column(name = "carbs") private Double carbs;
    @Column(name = "fats") private Double fats;
    @Column(name = "fiber") private Double fiber;
    @Column(name = "sugar") private Double sugar;

    public MacroNutrients() {}
    public MacroNutrients(Double protein, Double carbs, Double fats, Double fiber, Double sugar){this.protein=protein;this.carbs=carbs;this.fats=fats;this.fiber=fiber;this.sugar=sugar;}
    public Double getProtein(){return protein;} public void setProtein(Double v){protein=v;}
    public Double getCarbs(){return carbs;} public void setCarbs(Double v){carbs=v;}
    public Double getFats(){return fats;} public void setFats(Double v){fats=v;}
    public Double getFiber(){return fiber;} public void setFiber(Double v){fiber=v;}
    public Double getSugar(){return sugar;} public void setSugar(Double v){sugar=v;}
    public static Builder builder(){return new Builder();}
    public static class Builder{private Double protein,carbs,fats,fiber,sugar;public Builder protein(Double v){protein=v;return this;}public Builder carbs(Double v){carbs=v;return this;}public Builder fats(Double v){fats=v;return this;}public Builder fiber(Double v){fiber=v;return this;}public Builder sugar(Double v){sugar=v;return this;}public MacroNutrients build(){return new MacroNutrients(protein,carbs,fats,fiber,sugar);}}
}
