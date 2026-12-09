package com.dev.quikkkk.modules.nutrition.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.nutrition.enums.ServingUnit;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.AttributeOverrides;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "foods", indexes = @Index(name = "idx_food_name", columnList = "name"))
public class Food extends BaseEntity {
    @Column(name = "name", nullable = false, length = 200) private String name;
    @Column(name = "brand", length = 200) private String brand;
    @Column(name = "serving_size") private Double servingSize;
    @Enumerated(EnumType.STRING) @Column(name = "serving_unit") private ServingUnit servingUnit;
    @Column(name = "calories_per_serving") private Integer caloriesPerServing;
    @Embedded @AttributeOverrides({
            @AttributeOverride(name = "protein", column = @Column(name = "protein_per_serving")),
            @AttributeOverride(name = "carbs", column = @Column(name = "carbs_per_serving")),
            @AttributeOverride(name = "fats", column = @Column(name = "fats_per_serving")),
            @AttributeOverride(name = "fiber", column = @Column(name = "fiber_per_serving")),
            @AttributeOverride(name = "sugar", column = @Column(name = "sugar_per_serving"))
    }) private MacroNutrients macrosPerServing;
    @Column(name = "barcode", length = 50) private String barcode;
    @Column(name = "active", nullable = false) private boolean active;
    public Food(){super();}
    public Food(String name,String brand,Double servingSize,ServingUnit servingUnit,Integer caloriesPerServing,MacroNutrients macrosPerServing,String barcode,boolean active){super();this.name=name;this.brand=brand;this.servingSize=servingSize;this.servingUnit=servingUnit;this.caloriesPerServing=caloriesPerServing;this.macrosPerServing=macrosPerServing;this.barcode=barcode;this.active=active;}
    public String getName(){return name;}public void setName(String v){name=v;}public String getBrand(){return brand;}public void setBrand(String v){brand=v;}public Double getServingSize(){return servingSize;}public void setServingSize(Double v){servingSize=v;}public ServingUnit getServingUnit(){return servingUnit;}public void setServingUnit(ServingUnit v){servingUnit=v;}public Integer getCaloriesPerServing(){return caloriesPerServing;}public void setCaloriesPerServing(Integer v){caloriesPerServing=v;}public MacroNutrients getMacrosPerServing(){return macrosPerServing;}public void setMacrosPerServing(MacroNutrients v){macrosPerServing=v;}public String getBarcode(){return barcode;}public void setBarcode(String v){barcode=v;}public boolean isActive(){return active;}public void setActive(boolean v){active=v;}
    public static Builder builder(){return new Builder();}
    public static class Builder{private String name,brand,barcode;private Double servingSize;private ServingUnit servingUnit;private Integer caloriesPerServing;private MacroNutrients macrosPerServing;private boolean active;private String id;private LocalDateTime createdDate,lastModifiedDate;private String createdBy,lastModifiedBy;public Builder name(String v){name=v;return this;}public Builder brand(String v){brand=v;return this;}public Builder servingSize(Double v){servingSize=v;return this;}public Builder servingUnit(ServingUnit v){servingUnit=v;return this;}public Builder caloriesPerServing(Integer v){caloriesPerServing=v;return this;}public Builder macrosPerServing(MacroNutrients v){macrosPerServing=v;return this;}public Builder barcode(String v){barcode=v;return this;}public Builder active(boolean v){active=v;return this;}public Builder id(String v){id=v;return this;}public Builder createdDate(LocalDateTime v){createdDate=v;return this;}public Builder lastModifiedDate(LocalDateTime v){lastModifiedDate=v;return this;}public Builder createdBy(String v){createdBy=v;return this;}public Builder lastModifiedBy(String v){lastModifiedBy=v;return this;}public Food build(){Food r=new Food(name,brand,servingSize,servingUnit,caloriesPerServing,macrosPerServing,barcode,active);r.setId(id);r.setCreatedDate(createdDate);r.setLastModifiedDate(lastModifiedDate);r.setCreatedBy(createdBy);r.setLastModifiedBy(lastModifiedBy);return r;}}
}
