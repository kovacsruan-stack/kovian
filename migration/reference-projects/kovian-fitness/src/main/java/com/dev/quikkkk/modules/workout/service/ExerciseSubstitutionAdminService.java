package com.dev.quikkkk.modules.workout.service;
import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.exception.BusinessException;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Service;
import java.util.*;

@Service
public class ExerciseSubstitutionAdminService {
 private final NamedParameterJdbcTemplate jdbc;
 public ExerciseSubstitutionAdminService(NamedParameterJdbcTemplate jdbc){this.jdbc=jdbc;}
 public Map<String,Object> profile(String exerciseId,Map<String,Object> r){
  ensure(exerciseId);
  jdbc.update("""
   INSERT INTO exercise_substitution_profiles(exercise_id,movement_pattern,training_role,goals,restrictions,tags,notes)
   VALUES(:id,:pattern,:role,:goals,:restrictions,:tags,:notes)
   ON CONFLICT(exercise_id) DO UPDATE SET movement_pattern=EXCLUDED.movement_pattern,training_role=EXCLUDED.training_role,goals=EXCLUDED.goals,restrictions=EXCLUDED.restrictions,tags=EXCLUDED.tags,notes=EXCLUDED.notes,updated_date=CURRENT_TIMESTAMP
   """,new MapSqlParameterSource().addValue("id",exerciseId).addValue("pattern",r.get("movementPattern")).addValue("role",r.get("trainingRole")).addValue("goals",r.get("goals")).addValue("restrictions",r.get("restrictions")).addValue("tags",r.get("tags")).addValue("notes",r.get("notes")));
  return jdbc.queryForMap("SELECT * FROM exercise_substitution_profiles WHERE exercise_id=:id",Map.of("id",exerciseId));
 }
 public Map<String,Object> rule(Map<String,Object> r){
  String s=String.valueOf(r.getOrDefault("sourceExerciseId","")),t=String.valueOf(r.getOrDefault("targetExerciseId",""));
  ensure(s);ensure(t);String id=UUID.randomUUID().toString();
  jdbc.update("""
   INSERT INTO exercise_substitution_rules(id,source_exercise_id,target_exercise_id,movement_pattern,reason,priority,required_equipment,excluded_equipment,required_tags,excluded_tags,evidence_chunk_id)
   VALUES(:id,:s,:t,:pattern,:reason,:priority,:requiredEq,:excludedEq,:requiredTags,:excludedTags,:evidence)
   """,new MapSqlParameterSource().addValue("id",id).addValue("s",s).addValue("t",t).addValue("pattern",r.get("movementPattern")).addValue("reason",r.get("reason")).addValue("priority",r.getOrDefault("priority",0)).addValue("requiredEq",r.get("requiredEquipment")).addValue("excludedEq",r.get("excludedEquipment")).addValue("requiredTags",r.get("requiredTags")).addValue("excludedTags",r.get("excludedTags")).addValue("evidence",r.get("evidenceChunkId")));
  return jdbc.queryForMap("SELECT * FROM exercise_substitution_rules WHERE id=:id",Map.of("id",id));
 }
 private void ensure(String id){if(id==null||id.isBlank()||!Objects.equals(jdbc.queryForObject("SELECT COUNT(*) FROM exercises WHERE id=:id AND active=true",Map.of("id",id),Integer.class),1))throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);}
}