package com.dev.quikkkk.modules.workout.service;
import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.ai.service.StudentContextService;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Service;
import java.util.*;
@Service
public class ExerciseSubstitutionService {
 private final NamedParameterJdbcTemplate jdbc; private final StudentContextService context;
 public ExerciseSubstitutionService(NamedParameterJdbcTemplate jdbc,StudentContextService context){this.jdbc=jdbc;this.context=context;}
 public List<Map<String,Object>> suggest(UserPrincipal p,String clientId,String exerciseId,String goal,String restriction,String equipment,int limit){
  Map<String,Object> student=context.build(p,clientId);
  int safe=Math.max(1,Math.min(limit,20));
  MapSqlParameterSource q=new MapSqlParameterSource().addValue("source",exerciseId).addValue("goal",blank(goal)).addValue("restriction",blank(restriction)).addValue("equipment",blank(equipment)).addValue("limit",safe);
  return jdbc.query("""
   SELECT e.id,e.name,e.original_name,e.category,e.primary_muscle_group,e.equipment,e.difficulty,e.video_url,e.image_url,
          esp.movement_pattern,esp.training_role,esp.goals,esp.restrictions,esp.tags,
          r.reason,r.priority,r.required_equipment,r.excluded_equipment,kc.title evidence_title,ks.name evidence_source,
          (r.priority + CASE WHEN :goal IS NOT NULL AND lower(COALESCE(esp.goals,'')) LIKE '%'||lower(:goal)||'%' THEN 20 ELSE 0 END +
           CASE WHEN :restriction IS NOT NULL AND lower(COALESCE(esp.restrictions,'')) LIKE '%'||lower(:restriction)||'%' THEN 20 ELSE 0 END +
           CASE WHEN :equipment IS NULL OR lower(COALESCE(e.equipment,'')) LIKE '%'||lower(:equipment)||'%' THEN 10 ELSE 0 END) score
   FROM exercise_substitution_rules r JOIN exercises e ON e.id=r.target_exercise_id AND e.active=true
   LEFT JOIN exercise_substitution_profiles esp ON esp.exercise_id=e.id
   LEFT JOIN knowledge_chunks kc ON kc.id=r.evidence_chunk_id
   LEFT JOIN knowledge_documents kd ON kd.id=kc.document_id
   LEFT JOIN knowledge_sources ks ON ks.id=kd.source_id
   WHERE r.active=true AND r.source_exercise_id=:source
     AND (:equipment IS NULL OR COALESCE(r.excluded_equipment,'') NOT ILIKE '%'||:equipment||'%' OR COALESCE(e.equipment,'') ILIKE '%'||:equipment||'%')
     AND (:restriction IS NULL OR COALESCE(esp.restrictions,'') ILIKE '%'||:restriction||'%' OR COALESCE(esp.restrictions,'')='')
   ORDER BY score DESC,e.name LIMIT :limit
  """,q,(rs,n)->{
   Map<String,Object> m=new LinkedHashMap<>();m.put("exerciseId",rs.getString("id"));m.put("name",rs.getString("name"));m.put("originalName",rs.getString("original_name"));m.put("category",rs.getString("category"));m.put("primaryMuscleGroup",rs.getString("primary_muscle_group"));m.put("equipment",rs.getString("equipment"));m.put("difficulty",rs.getString("difficulty"));m.put("movementPattern",rs.getString("movement_pattern"));m.put("trainingRole",rs.getString("training_role"));m.put("reason",rs.getString("reason"));m.put("priority",rs.getInt("priority"));m.put("score",rs.getInt("score"));m.put("evidenceTitle",rs.getString("evidence_title"));m.put("evidenceSource",rs.getString("evidence_source"));return m;
  });
 }
 private String blank(String s){return s==null||s.isBlank()?null:s.trim();}
}
