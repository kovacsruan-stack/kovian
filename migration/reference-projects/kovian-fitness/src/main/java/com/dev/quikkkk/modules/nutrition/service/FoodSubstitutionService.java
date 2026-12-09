package com.dev.quikkkk.modules.nutrition.service;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.ai.service.StudentContextService;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Service;
import java.util.*;

@Service
public class FoodSubstitutionService {
 private final NamedParameterJdbcTemplate jdbc; private final StudentContextService context;
 public FoodSubstitutionService(NamedParameterJdbcTemplate jdbc,StudentContextService context){this.jdbc=jdbc;this.context=context;}

 public List<Map<String,Object>> suggest(UserPrincipal p,String clientId,String foodId,String objective,String restriction,int limit){
  Map<String,Object> student=context.build(p,clientId); Map<String,Object> profile=(Map<String,Object>)student.getOrDefault("student",Map.of());
  String gender=String.valueOf(profile.getOrDefault("gender",""));
  int safe=Math.max(1,Math.min(limit,20));
  MapSqlParameterSource params=new MapSqlParameterSource().addValue("food",foodId).addValue("objective",blank(objective)).addValue("restriction",blank(restriction)).addValue("limit",safe);
  return jdbc.query("""
   SELECT f.id,f.name,f.brand,f.serving_size,f.serving_unit,f.calories_per_serving,
          f.protein_per_serving,f.carbs_per_serving,f.fats_per_serving,f.fiber_per_serving,f.sugar_per_serving,
          nfp.category,nfp.role,nfp.tags,nfp.dietary_tags,nfp.allergens,
          nsr.reason,nsr.priority,nsr.calorie_tolerance_pct,nsr.protein_tolerance_pct,nsr.carbs_tolerance_pct,nsr.fats_tolerance_pct,
          kc.title evidence_title,ks.name evidence_source,
          (nsr.priority + CASE WHEN :objective IS NOT NULL AND lower(COALESCE(nfp.role,'')) LIKE '%'||lower(:objective)||'%' THEN 20 ELSE 0 END +
           CASE WHEN :restriction IS NOT NULL AND lower(COALESCE(nfp.dietary_tags,'')) LIKE '%'||lower(:restriction)||'%' THEN 20 ELSE 0 END) score
   FROM nutrition_food_substitution_rules nsr
   JOIN foods f ON f.id=nsr.target_food_id AND f.active=true
   LEFT JOIN nutrition_food_profiles nfp ON nfp.food_id=f.id
   LEFT JOIN knowledge_chunks kc ON kc.id=nsr.evidence_chunk_id
   LEFT JOIN knowledge_documents kd ON kd.id=kc.document_id
   LEFT JOIN knowledge_sources ks ON ks.id=kd.source_id
   WHERE nsr.active=true AND nsr.source_food_id=:food
     AND (:restriction IS NULL OR nfp.food_id IS NULL OR COALESCE(nfp.dietary_tags,'') ILIKE '%'||:restriction||'%' OR COALESCE(nfp.allergens,'') NOT ILIKE '%'||:restriction||'%')
   ORDER BY score DESC, f.name LIMIT :limit
  """,params,(rs,n)->{
   Map<String,Object> m=new LinkedHashMap<>(); m.put("foodId",rs.getString("id"));m.put("name",rs.getString("name"));m.put("brand",rs.getString("brand"));m.put("servingSize",rs.getObject("serving_size"));m.put("servingUnit",rs.getString("serving_unit"));m.put("calories",rs.getObject("calories_per_serving"));m.put("protein",rs.getObject("protein_per_serving"));m.put("carbs",rs.getObject("carbs_per_serving"));m.put("fats",rs.getObject("fats_per_serving"));m.put("fiber",rs.getObject("fiber_per_serving"));m.put("sugar",rs.getObject("sugar_per_serving"));m.put("category",rs.getString("category"));m.put("role",rs.getString("role"));m.put("reason",rs.getString("reason"));m.put("priority",rs.getInt("priority"));m.put("score",rs.getInt("score"));m.put("evidenceTitle",rs.getString("evidence_title"));m.put("evidenceSource",rs.getString("evidence_source"));return m;
  });
 }
 private String blank(String v){return v==null||v.isBlank()?null:v.trim();}
}
