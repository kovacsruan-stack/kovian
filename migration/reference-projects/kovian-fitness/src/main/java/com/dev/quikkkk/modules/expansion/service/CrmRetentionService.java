package com.dev.quikkkk.modules.expansion.service;

import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.security.UserPrincipal;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
public class CrmRetentionService {
 private final NamedParameterJdbcTemplate jdbc; private final BusinessUnitAccessPolicy unitPolicy;
 public CrmRetentionService(NamedParameterJdbcTemplate jdbc,BusinessUnitAccessPolicy unitPolicy){this.jdbc=jdbc;this.unitPolicy=unitPolicy;}

 @Transactional(readOnly=true)
 public Map<String,Object> pipeline(UserPrincipal p){
  String unit=unitPolicy.resolve(p); String trainer=trainerId(p,unit); Map<String,Object> out=new LinkedHashMap<>();
  out.put("stages",jdbc.queryForList("SELECT s.id,s.name,s.position,s.probability,s.active,COUNT(l.id) lead_count, COALESCE(SUM(l.estimated_value),0) pipeline_value FROM sales_funnel_stages s LEFT JOIN growth_leads l ON l.trainer_id=s.trainer_id AND l.business_unit_id=:unit AND l.status=s.name WHERE s.trainer_id=:trainer GROUP BY s.id,s.name,s.position,s.probability,s.active ORDER BY s.position,s.id",new MapSqlParameterSource().addValue("trainer",trainer).addValue("unit",unit)));
  out.put("leads",jdbc.queryForList("SELECT l.*,s.position stage_position,s.probability stage_probability FROM growth_leads l LEFT JOIN sales_funnel_stages s ON s.trainer_id=l.trainer_id AND s.name=l.status WHERE l.trainer_id=:trainer AND l.business_unit_id=:unit ORDER BY COALESCE(l.next_action_at,l.created_date),l.id",new MapSqlParameterSource().addValue("trainer",trainer).addValue("unit",unit)));
  return out;
 }

 @Transactional
 public Map<String,Object> createStage(UserPrincipal p,String name,int position,Double probability){
  String unit=unitPolicy.resolve(p); String trainer=trainerId(p,unit); String n=required(name,120);
  if(position<0||probability!=null&&(probability<0||probability>100))throw invalid();
  String id=UUID.randomUUID().toString();
  try{jdbc.update("INSERT INTO sales_funnel_stages(id,trainer_id,name,position,probability,business_unit_id) VALUES(:id,:trainer,:name,:position,:probability,:unit)",
    new MapSqlParameterSource().addValue("id",id).addValue("trainer",trainer).addValue("name",n).addValue("position",position).addValue("probability",probability).addValue("unit",unit));}
  catch(Exception e){throw invalid();}
  return one("SELECT * FROM sales_funnel_stages WHERE id=:id",Map.of("id",id));
 }

 @Transactional
 public Map<String,Object> createLead(UserPrincipal p,String name,String email,String phone,String source,Double value,String nextAction,String notes){
  String unit=unitPolicy.resolve(p); String trainer=trainerId(p,unit); String n=required(name,160);
  if(value!=null&&value<0)throw invalid();
  String stage=jdbc.queryForObject("""
   SELECT name FROM sales_funnel_stages WHERE trainer_id=:trainer AND business_unit_id=:unit AND active=true
   ORDER BY position,id LIMIT 1
   """,new MapSqlParameterSource().addValue("trainer",trainer).addValue("unit",unit),String.class);
  if(stage==null)throw invalid();
  String id=UUID.randomUUID().toString();
  jdbc.update("""
   INSERT INTO growth_leads(id,trainer_id,name,email,phone,source,status,estimated_value,next_action_at,notes,business_unit_id)
   VALUES(:id,:trainer,:name,:email,:phone,:source,:status,:value,:nextAction,:notes,:unit)
   """,new MapSqlParameterSource().addValue("id",id).addValue("trainer",trainer).addValue("name",n)
    .addValue("email",blank(email)).addValue("phone",blank(phone)).addValue("source",blank(source))
    .addValue("status",stage).addValue("value",value).addValue("unit",unit).addValue("nextAction",nextAction).addValue("notes",notes));
  Map<String,Object> lead=one("SELECT * FROM growth_leads WHERE id=:id",Map.of("id",id));
  Map<String,Object> st=one("SELECT id FROM sales_funnel_stages WHERE trainer_id=:trainer AND business_unit_id=:unit AND name=:name",Map.of("trainer",trainer,"unit",unit,"name",stage));
  jdbc.update("INSERT INTO lead_stage_history(id,lead_id,stage_id) VALUES(:id,:lead,:stage)",
    Map.of("id",UUID.randomUUID().toString(),"lead",id,"stage",st.get("id")));
  return lead;
 }

 @Transactional
 public Map<String,Object> moveLead(UserPrincipal p,String leadId,String stageId){
  String unit=unitPolicy.resolve(p); String trainer=trainerId(p,unit);
  Map<String,Object> lead=one("SELECT id,status FROM growth_leads WHERE id=:id AND trainer_id=:trainer AND business_unit_id=:unit FOR UPDATE",Map.of("id",leadId,"trainer",trainer,"unit",unit));
  Map<String,Object> stage=one("SELECT id,name FROM sales_funnel_stages WHERE id=:id AND trainer_id=:trainer AND business_unit_id=:unit AND active=true",Map.of("id",stageId,"trainer",trainer,"unit",unit));
  String old=(String)lead.get("status"), next=(String)stage.get("name");
  if(Objects.equals(old,next))return lead;
  jdbc.update("UPDATE lead_stage_history SET exited_at=CURRENT_TIMESTAMP WHERE lead_id=:lead AND exited_at IS NULL",Map.of("lead",leadId));
  jdbc.update("INSERT INTO lead_stage_history(id,lead_id,stage_id) VALUES(:id,:lead,:stage)",Map.of("id",UUID.randomUUID().toString(),"lead",leadId,"stage",stageId));
  jdbc.update("UPDATE growth_leads SET status=:status,last_modified_date=CURRENT_TIMESTAMP WHERE id=:lead AND trainer_id=:trainer AND business_unit_id=:unit",
    Map.of("status",next,"lead",leadId,"trainer",trainer,"unit",unit));
  return one("SELECT * FROM growth_leads WHERE id=:id",Map.of("id",leadId));
 }

 @Transactional(readOnly=true)
 public List<Map<String,Object>> leadHistory(UserPrincipal p,String leadId){
  String unit=unitPolicy.resolve(p); String trainer=trainerId(p,unit);
  ensureLead(trainer,unit,leadId);
  return jdbc.queryForList("""
   SELECT h.*,s.name stage_name,s.position,s.probability
   FROM lead_stage_history h JOIN sales_funnel_stages s ON s.id=h.stage_id
   JOIN growth_leads l ON l.id=h.lead_id
   WHERE h.lead_id=:lead AND l.trainer_id=:trainer AND l.business_unit_id=:unit
   ORDER BY h.entered_at,h.id
   """,new MapSqlParameterSource().addValue("lead",leadId).addValue("trainer",trainer).addValue("unit",unit));
 }

 @Transactional(readOnly=true)
 public List<Map<String,Object>> retention(UserPrincipal p,boolean unresolvedOnly,int page,int size){
  String unit=unitPolicy.resolve(p); String trainer=trainerId(p,unit); int limit=Math.min(Math.max(size,1),100),offset=Math.max(page,0)*limit;
  String extra=unresolvedOnly?" AND resolved=false":"";
  return jdbc.queryForList("""
   SELECT r.*,u.contact_email client_email FROM retention_alerts r
   JOIN client_profiles c ON c.id=r.client_id JOIN users u ON u.id=c.user_id
   WHERE r.trainer_id=:trainer AND r.business_unit_id=:unit
   """+extra+"""
   ORDER BY r.resolved ASC,r.severity DESC,r.score DESC NULLS LAST,r.created_date DESC,r.id DESC
   LIMIT :limit OFFSET :offset
   """,new MapSqlParameterSource().addValue("trainer",trainer).addValue("unit",unit).addValue("limit",limit).addValue("offset",offset));
 }

 @Transactional
 public Map<String,Object> resolve(UserPrincipal p,String alertId){
  String unit=unitPolicy.resolve(p); String trainer=trainerId(p,unit);
  int n=jdbc.update("UPDATE retention_alerts SET resolved=true,resolved_at=CURRENT_TIMESTAMP WHERE id=:id AND trainer_id=:trainer AND business_unit_id=:unit AND resolved=false",Map.of("id",alertId,"trainer",trainer,"unit",unit));
  if(n==0)throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);
  return one("SELECT * FROM retention_alerts WHERE id=:id AND trainer_id=:trainer AND business_unit_id=:unit",Map.of("id",alertId,"trainer",trainer,"unit",unit));
 }

 @Transactional
 public Map<String,Object> createAlert(UserPrincipal p,String clientId,String type,String severity,Double score,String reason){
  String unit=unitPolicy.resolve(p); String trainer=trainerId(p,unit); ensureClientRelation(trainer,unit,clientId);
  if(score!=null&&(score<0||score>100))throw invalid();
  String sev=severity==null?"MEDIUM":severity.trim().toUpperCase(Locale.ROOT);
  if(!Set.of("LOW","MEDIUM","HIGH","CRITICAL").contains(sev))throw invalid();
  String id=UUID.randomUUID().toString();
  try{jdbc.update("INSERT INTO retention_alerts(id,trainer_id,client_id,alert_type,severity,score,reason,business_unit_id) VALUES(:id,:trainer,:client,:type,:severity,:score,:reason,:unit)",
   new MapSqlParameterSource().addValue("id",id).addValue("trainer",trainer).addValue("client",clientId).addValue("unit",unit).addValue("type",type).addValue("severity",sev).addValue("score",score).addValue("reason",reason));}
  catch(Exception e){throw invalid();}
  return one("SELECT * FROM retention_alerts WHERE id=:id",Map.of("id",id));
 }

 private void ensureClientRelation(String trainer,String unit,String client){
  int n=jdbc.queryForObject("""
   SELECT COUNT(*) FROM attendances a JOIN training_sessions ts ON ts.id=a.session_id
   WHERE ts.trainer_id=:trainer AND ts.business_unit_id=:unit AND a.client_id=:client
   """,Map.of("trainer",trainer,"unit",unit,"client",client),Integer.class);
  if(n==0)throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);
 }
 private void ensureLead(String trainer,String unit,String lead){if(!exists("SELECT 1 FROM growth_leads WHERE id=:lead AND trainer_id=:trainer AND business_unit_id=:unit",Map.of("lead",lead,"trainer",trainer,"unit",unit)))throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);}
 private boolean exists(String sql,Map<String,Object> p){return !jdbc.query(sql,p,rs->{return rs.next();});}
 private String trainerId(UserPrincipal p,String unit){try{return jdbc.queryForObject("SELECT COALESCE((SELECT id FROM trainer_profiles WHERE user_id=:uid AND active=true LIMIT 1),(SELECT owner_trainer_id FROM team_members WHERE user_id=:uid AND business_unit_id=:unit AND active=true LIMIT 1))",Map.of("uid",p.id(),"unit",unit),String.class);}catch(Exception e){throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);}}
 private Map<String,Object> one(String sql,Map<String,Object> p){try{return jdbc.queryForMap(sql,p);}catch(Exception e){throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);}}
 private String required(String s,int max){if(s==null||s.isBlank()||s.trim().length()>max)throw invalid();return s.trim();}
 private String blank(String s){return s==null||s.isBlank()?null:s.trim();}
 private BusinessException invalid(){return new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);}
}
