package com.dev.quikkkk.modules.assessment.service;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.expansion.service.BusinessUnitAccessPolicy;
import com.dev.quikkkk.core.utils.SecurityUtils;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
public class AssessmentProtocolService {
 private final NamedParameterJdbcTemplate jdbc; private final BusinessUnitAccessPolicy bu;
 public AssessmentProtocolService(NamedParameterJdbcTemplate jdbc,BusinessUnitAccessPolicy bu){this.jdbc=jdbc;this.bu=bu;}

 @Transactional(readOnly=true)
 public List<Map<String,Object>> list(UserPrincipal p){
  String unit=bu.resolve(p);
  return jdbc.queryForList("SELECT id,name,assessment_type,objective,population,protocol,equipment,execution,interpretation,normative_reference,contraindications,evidence_notes,active FROM assessment_protocols WHERE business_unit_id=:unit ORDER BY name",Map.of("unit",unit));
 }
 @Transactional
 public Map<String,Object> create(UserPrincipal p, Map<String,Object> r){
  String name=String.valueOf(r.getOrDefault("name","")).trim(); if(name.isBlank())throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);
  String unit=bu.resolve(p),id=UUID.randomUUID().toString();
  jdbc.update("""
INSERT INTO assessment_protocols(id,business_unit_id,name,assessment_type,objective,population,protocol,equipment,execution,interpretation,normative_reference,contraindications,evidence_notes)
 VALUES(:id,:unit,:name,:type,:objective,:population,:protocol,:equipment,:execution,:interpretation,:normative,:contraindications,:evidence)""",
   new MapSqlParameterSource().addValue("id",id).addValue("unit",unit).addValue("name",name).addValue("type",r.get("assessmentType")).addValue("objective",r.get("objective")).addValue("population",r.get("population")).addValue("protocol",r.get("protocol")).addValue("equipment",r.get("equipment")).addValue("execution",r.get("execution")).addValue("interpretation",r.get("interpretation")).addValue("normative",r.get("normativeReference")).addValue("contraindications",r.get("contraindications")).addValue("evidence",r.get("evidenceNotes")));
  return one(id,unit);
 }
 @Transactional
 public Map<String,Object> addTest(UserPrincipal p,String protocolId,Map<String,Object> r){
  String unit=bu.resolve(p); ensureProtocol(protocolId,unit);
  String name=String.valueOf(r.getOrDefault("name","")).trim(); if(name.isBlank())throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);
  String id=UUID.randomUUID().toString();
  jdbc.update("""
INSERT INTO assessment_tests(id,protocol_id,name,metric,unit,result_type,min_value,max_value,instructions,sort_order)
 VALUES(:id,:protocol,:name,:metric,:unit,:type,:min,:max,:instructions,:sort)""",new MapSqlParameterSource().addValue("id",id).addValue("protocol",protocolId).addValue("name",name).addValue("metric",r.get("metric")).addValue("unit",r.get("unit")).addValue("type",r.getOrDefault("resultType","NUMBER")).addValue("min",r.get("minValue")).addValue("max",r.get("maxValue")).addValue("instructions",r.get("instructions")).addValue("sort",r.getOrDefault("sortOrder",0)));
  return jdbc.queryForMap("SELECT * FROM assessment_tests WHERE id=:id",Map.of("id",id));
 }
 @Transactional(readOnly=true)
 public List<Map<String,Object>> tests(UserPrincipal p,String protocolId){ensureProtocol(protocolId,bu.resolve(p));return jdbc.queryForList("SELECT * FROM assessment_tests WHERE protocol_id=:protocol AND active=true ORDER BY sort_order,name",Map.of("protocol",protocolId));}
 @Transactional
 public Map<String,Object> record(UserPrincipal p,String clientId,String protocolId,String testId,String assessmentId,Map<String,Object> r){
  String unit=bu.resolve(p);ensureProtocol(protocolId,unit);ensureClient(clientId,unit); 
  Integer ok=jdbc.queryForObject("SELECT COUNT(*) FROM assessment_tests WHERE id=:test AND protocol_id=:protocol AND active=true",Map.of("test",testId,"protocol",protocolId),Integer.class);
  if(!Objects.equals(ok,1))throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);
  String id=UUID.randomUUID().toString();
  jdbc.update("""
INSERT INTO assessment_results(id,client_id,protocol_id,test_id,assessment_id,result_value,result_text,measured_at,interpretation,limitations,created_by)
 VALUES(:id,:client,:protocol,:test,:assessment,:value,:text,COALESCE(CAST(:date AS TIMESTAMP),CURRENT_TIMESTAMP),:interpretation,:limitations,:user)""",
   new MapSqlParameterSource().addValue("id",id).addValue("client",clientId).addValue("protocol",protocolId).addValue("test",testId).addValue("assessment",assessmentId).addValue("value",r.get("resultValue")).addValue("text",r.get("resultText")).addValue("date",r.get("measuredAt")).addValue("interpretation",r.get("interpretation")).addValue("limitations",r.get("limitations")).addValue("user",p.id()));
  return jdbc.queryForMap("SELECT * FROM assessment_results WHERE id=:id",Map.of("id",id));
 }
 @Transactional(readOnly=true)
 public List<Map<String,Object>> history(UserPrincipal p,String clientId){
  String unit=bu.resolve(p); ensureClient(clientId,unit);
  if(SecurityUtils.isClient()){String uid=SecurityUtils.getCurrentUserId();Integer own=jdbc.queryForObject("SELECT COUNT(*) FROM client_profiles WHERE id=:client AND user_id=:uid",Map.of("client",clientId,"uid",uid),Integer.class);if(!Objects.equals(own,1))throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);}
  return jdbc.queryForList("""
SELECT ar.*,ap.name protocol_name,at.name test_name,at.metric,at.unit FROM assessment_results ar JOIN assessment_protocols ap ON ap.id=ar.protocol_id JOIN assessment_tests at ON at.id=ar.test_id WHERE ar.client_id=:client ORDER BY ar.measured_at DESC LIMIT 200""",Map.of("client",clientId));}
 private Map<String,Object> one(String id,String unit){return jdbc.queryForMap("SELECT * FROM assessment_protocols WHERE id=:id AND business_unit_id=:unit",Map.of("id",id,"unit",unit));}
 private void ensureProtocol(String id,String unit){if(!Objects.equals(jdbc.queryForObject("SELECT COUNT(*) FROM assessment_protocols WHERE id=:id AND business_unit_id=:unit",Map.of("id",id,"unit",unit),Integer.class),1))throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);}
 private void ensureClient(String id,String unit){if(!Objects.equals(jdbc.queryForObject("SELECT COUNT(*) FROM client_profiles WHERE id=:id AND business_unit_id=:unit AND active=true",Map.of("id",id,"unit",unit),Integer.class),1))throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);}
}