package com.dev.quikkkk.modules.nutrition.service;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.expansion.service.BusinessUnitAccessPolicy;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Service;
import java.util.*;
@Service
public class FoodSubstitutionAdminService {
 private final NamedParameterJdbcTemplate jdbc; private final BusinessUnitAccessPolicy bu;
 public FoodSubstitutionAdminService(NamedParameterJdbcTemplate jdbc,BusinessUnitAccessPolicy bu){this.jdbc=jdbc;this.bu=bu;}
 public Map<String,Object> profile(UserPrincipal p,String foodId,Map<String,Object> r){
  ensureFood(foodId); String id=foodId;
   jdbc.update("""
   INSERT INTO nutrition_food_profiles(food_id,category,role,tags,dietary_tags,allergens,preparation,notes)
  VALUES(:id,:category,:role,:tags,:dietary,:allergens,:prep,:notes)
  ON CONFLICT(food_id) DO UPDATE SET category=EXCLUDED.category,role=EXCLUDED.role,tags=EXCLUDED.tags,dietary_tags=EXCLUDED.dietary_tags,allergens=EXCLUDED.allergens,preparation=EXCLUDED.preparation,notes=EXCLUDED.notes,updated_date=CURRENT_TIMESTAMP""",
  new MapSqlParameterSource().addValue("id",id).addValue("category",r.get("category")).addValue("role",r.get("role")).addValue("tags",r.get("tags")).addValue("dietary",r.get("dietaryTags")).addValue("allergens",r.get("allergens")).addValue("prep",r.get("preparation")).addValue("notes",r.get("notes")));
  return jdbc.queryForMap("SELECT * FROM nutrition_food_profiles WHERE food_id=:id",Map.of("id",id));
 }
 public Map<String,Object> rule(UserPrincipal p,Map<String,Object> r){
  String source=String.valueOf(r.getOrDefault("sourceFoodId",""));String target=String.valueOf(r.getOrDefault("targetFoodId",""));
  ensureFood(source);ensureFood(target);String id=UUID.randomUUID().toString();
  jdbc.update("""
   INSERT INTO nutrition_food_substitution_rules(id,source_food_id,target_food_id,category,reason,priority,calorie_tolerance_pct,protein_tolerance_pct,carbs_tolerance_pct,fats_tolerance_pct,required_tags,excluded_tags,evidence_chunk_id)
  VALUES(:id,:source,:target,:category,:reason,:priority,:cal,:protein,:carbs,:fats,:required,:excluded,:evidence)""",
  new MapSqlParameterSource().addValue("id",id).addValue("source",source).addValue("target",target).addValue("category",r.get("category")).addValue("reason",r.get("reason")).addValue("priority",r.getOrDefault("priority",0)).addValue("cal",r.get("calorieTolerancePct")).addValue("protein",r.get("proteinTolerancePct")).addValue("carbs",r.get("carbsTolerancePct")).addValue("fats",r.get("fatsTolerancePct")).addValue("required",r.get("requiredTags")).addValue("excluded",r.get("excludedTags")).addValue("evidence",r.get("evidenceChunkId")));
  return jdbc.queryForMap("SELECT * FROM nutrition_food_substitution_rules WHERE id=:id",Map.of("id",id));
 }
 private void ensureFood(String id){if(id==null||id.isBlank()||!Objects.equals(jdbc.queryForObject("SELECT COUNT(*) FROM foods WHERE id=:id AND active=true",Map.of("id",id),Integer.class),1))throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);}
}
