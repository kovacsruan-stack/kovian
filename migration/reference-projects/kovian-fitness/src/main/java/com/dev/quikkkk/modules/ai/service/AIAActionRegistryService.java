package com.dev.quikkkk.modules.ai.service;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.user.service.TrainerClientAccessPolicy;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
@Service
public class AIAActionRegistryService {
 private final NamedParameterJdbcTemplate jdbc; private final TrainerClientAccessPolicy access; private final ObjectMapper mapper; private final List<DomainActionHandler> handlers; private final AIAActionFailureService failureService; private final AIAActionExecutionService executionService; private final AIAActionClaimService claimService; private final MeterRegistry meters;
 private static final Set<String> ALLOWED=Set.of("MARK_RECOMMENDATION_APPLIED","OPEN_FOR_MANUAL_APPLICATION","APPLY_WORKOUT_EXERCISE_SUBSTITUTION","APPLY_NUTRITION_FOOD_SUBSTITUTION");
 public AIAActionRegistryService(NamedParameterJdbcTemplate jdbc,TrainerClientAccessPolicy access,ObjectMapper mapper,List<DomainActionHandler> handlers,AIAActionFailureService failureService,AIAActionExecutionService executionService,AIAActionClaimService claimService,MeterRegistry meters){this.jdbc=jdbc;this.access=access;this.mapper=mapper;this.handlers=handlers;this.failureService=failureService;this.executionService=executionService;this.claimService=claimService;this.meters=meters;}
 @Transactional
 public Map<String,Object> preview(UserPrincipal p,String clientId,String reviewId,String type,String payload,String preview){
  assertAccess(clientId); String t=required(type).toUpperCase(Locale.ROOT); if(!ALLOWED.contains(t))throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.INVALID_REQUEST);
  Map<String,Object> review=jdbc.queryForMap("SELECT status,client_id,reviewer_user_id,reviewed_date FROM ai_recommendation_reviews WHERE id=:id",Map.of("id",reviewId));
  if(!clientId.equals(String.valueOf(review.get("client_id")))||!"APPROVED".equals(review.get("status")))throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.FORBIDDEN_ACCESS);
  String id=UUID.randomUUID().toString();
  String normalizedPayload=required(payload);
  String generatedPreview=preview;
  try {
   DomainActionHandler h=handler(t);
   if(h!=null) generatedPreview=mapper.writeValueAsString(h.preview(p,clientId,mapper.readValue(normalizedPayload,new TypeReference<Map<String,Object>>(){})));
  } catch(BusinessException e){throw e;} catch(Exception e){throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.INVALID_REQUEST);}
  MapSqlParameterSource actionParams=new MapSqlParameterSource().addValue("review",reviewId).addValue("type",t).addValue("payload",normalizedPayload);
  List<Map<String,Object>> existingRows=jdbc.queryForList("SELECT * FROM ai_action_registry WHERE recommendation_review_id=:review AND action_type=:type AND action_payload=:payload AND status='PREVIEW' LIMIT 1",actionParams);
  if(!existingRows.isEmpty()){
   meters.counter("teamrk.ai.action.preview","action_type",t,"result","reused").increment();
   return existingRows.get(0);
  }
  try {
   jdbc.update("INSERT INTO ai_action_registry(id,recommendation_review_id,client_id,action_type,action_payload,preview,status,requested_by,approved_by,approved_date) VALUES(:id,:review,:client,:type,:payload,:preview,'PREVIEW',:user,:approvedBy,:approvedDate)",new MapSqlParameterSource().addValue("id",id).addValue("review",reviewId).addValue("client",clientId).addValue("type",t).addValue("payload",normalizedPayload).addValue("preview",generatedPreview).addValue("user",p.id()).addValue("approvedBy",review.get("reviewer_user_id")).addValue("approvedDate",review.get("reviewed_date")));
  } catch(org.springframework.dao.DuplicateKeyException e) {
   List<Map<String,Object>> concurrent=jdbc.queryForList("SELECT * FROM ai_action_registry WHERE recommendation_review_id=:review AND action_type=:type AND action_payload=:payload AND status='PREVIEW' LIMIT 1",actionParams);
   if(!concurrent.isEmpty()){
    meters.counter("teamrk.ai.action.preview","action_type",t,"result","race_reused").increment();
    return concurrent.get(0);
   }
   throw e;
  }
  meters.counter("teamrk.ai.action.preview","action_type",t,"result","created").increment();
  return get(id);
 }
 public Map<String,Object> execute(UserPrincipal p,String clientId,String actionId){
  assertAccess(clientId);
  Map<String,Object> action=jdbc.queryForMap(
   "SELECT * FROM ai_action_registry WHERE id=:id AND client_id=:client",
   Map.of("id",actionId,"client",clientId)
  );
  if(!"PREVIEW".equals(action.get("status")))throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.INVALID_REQUEST);
  String actionType=String.valueOf(action.get("action_type"));
  long started=System.nanoTime();
  claimService.claim(clientId,actionId);
  try {
   executionService.executeClaimed(p,clientId,actionId);
   recordMetric(actionType,"success",started);
   return get(actionId);
  } catch(BusinessException ex) {
   failureService.recordExecutionFailure(actionId,clientId,actionType,"unknown",ex.getMessage());
   recordMetric(actionType,"failure",started);
   throw ex;
  } catch(Exception ex) {
   failureService.recordExecutionFailure(actionId,clientId,actionType,"unknown",ex.getMessage());
   recordMetric(actionType,"failure",started);
   throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.INVALID_REQUEST);
  }
 }
 @Transactional(readOnly=true)
 public List<Map<String,Object>> audit(UserPrincipal p,String clientId,String actionId){assertAccess(clientId);return jdbc.queryForList("SELECT * FROM ai_action_audit_snapshots WHERE action_id=:action AND client_id=:client ORDER BY created_date",Map.of("action",actionId,"client",clientId));}
 @Transactional
 public Map<String,Object> rollback(UserPrincipal p,String clientId,String actionId){
  assertAccess(clientId);
  Map<String,Object> a=jdbc.queryForMap("SELECT * FROM ai_action_registry WHERE id=:id AND client_id=:client",Map.of("id",actionId,"client",clientId));
  if(!"EXECUTED".equals(a.get("status"))||a.get("rollback_of_action_id")!=null)throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.INVALID_REQUEST);
  Map<String,Object> snap=jdbc.queryForMap("SELECT before_state,after_state FROM ai_action_audit_snapshots WHERE action_id=:action ORDER BY created_date DESC LIMIT 1",Map.of("action",actionId));
  try{
   DomainActionHandler h=handler(String.valueOf(a.get("action_type"))); if(h==null)throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.INVALID_REQUEST);
   Map<String,Object> payload=mapper.readValue(String.valueOf(a.get("action_payload")),new TypeReference<Map<String,Object>>(){});
   Map<String,Object> before=mapper.readValue(String.valueOf(snap.get("before_state")),new TypeReference<Map<String,Object>>(){});
   Map<String,Object> after=mapper.readValue(String.valueOf(snap.get("after_state")),new TypeReference<Map<String,Object>>(){});
   Map<String,Object> restored=h.rollback(p,clientId,payload,before,after);
   jdbc.update("UPDATE ai_action_registry SET status='ROLLED_BACK',rollback_of_action_id=:rollback,rolled_back_by=:user,rolled_back_date=:date WHERE id=:id",new MapSqlParameterSource().addValue("rollback",actionId).addValue("user",p.id()).addValue("date",LocalDateTime.now()).addValue("id",actionId));
   jdbc.update("INSERT INTO ai_action_audit_snapshots(id,action_id,client_id,phase,entity_type,entity_id,before_state,after_state,changed_fields,created_by) VALUES(:id,:action,:client,'ROLLBACK',:type,:entity,:before,:after,:changed,:user)",new MapSqlParameterSource().addValue("id",UUID.randomUUID().toString()).addValue("action",actionId).addValue("client",clientId).addValue("type",a.get("action_type")).addValue("entity",payload.getOrDefault("workoutPlanExerciseId",payload.getOrDefault("mealFoodId","unknown"))).addValue("before",mapper.writeValueAsString(after)).addValue("after",mapper.writeValueAsString(restored)).addValue("changed",mapper.writeValueAsString(Map.of("rollback",true))).addValue("user",p.id()));
   meters.counter("teamrk.ai.action.rollback","action_type",String.valueOf(a.get("action_type")),"result","success").increment();
   return get(actionId);
  }catch(BusinessException e){
   meters.counter("teamrk.ai.action.rollback","action_type",String.valueOf(a.get("action_type")),"result","failure").increment();
   throw e;
  }catch(Exception e){
   meters.counter("teamrk.ai.action.rollback","action_type",String.valueOf(a.get("action_type")),"result","failure").increment();
   throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.INVALID_REQUEST);
  }
 }
 private void recordMetric(String actionType,String result,long started){
  meters.counter("teamrk.ai.action.execution.count","action_type",actionType,"result",result).increment();
  meters.timer("teamrk.ai.action.execution.duration","action_type",actionType,"result",result)
   .record(Duration.ofNanos(System.nanoTime()-started));
 }
 private DomainActionHandler handler(String type){return handlers.stream().filter(h->h.supports(type)).findFirst().orElse(null);}
 @Transactional(readOnly=true)
 public Map<String,Object> catalog(UserPrincipal p,String clientId){
  assertAccess(clientId);
  List<Map<String,Object>> workoutItems=jdbc.queryForList("""
   SELECT wpe.id, wpe.exercise_id AS source_exercise_id, se.name AS source_exercise_name,
          wp.id AS workout_plan_id, wp.name AS workout_plan_name
   FROM workout_plan_exercises wpe
   JOIN exercises se ON se.id=wpe.exercise_id
   JOIN workout_plans wp ON wp.id=wpe.workout_plan_id
   JOIN client_workout_plans cwp ON cwp.workout_plan_id=wp.id
   WHERE cwp.client_id=:client AND se.active=true
   ORDER BY wp.name,wpe.position
   LIMIT 200
   """,Map.of("client",clientId));
  List<Map<String,Object>> exercises=jdbc.queryForList("""
   SELECT id,name FROM exercises WHERE active=true ORDER BY name LIMIT 300
   """,Map.of());
  List<Map<String,Object>> mealItems=jdbc.queryForList("""
   SELECT mf.id, mf.food_id AS source_food_id, sf.name AS source_food_name,
          mp.id AS meal_plan_id, mp.plan_date
   FROM meal_foods mf
   JOIN meals m ON m.id=mf.meal_id
   JOIN meal_plans mp ON mp.id=m.meal_plan_id
   JOIN foods sf ON sf.id=mf.food_id
   WHERE mp.client_id=:client AND sf.active=true
   ORDER BY mp.plan_date DESC
   LIMIT 300
   """,Map.of("client",clientId));
  List<Map<String,Object>> foods=jdbc.queryForList("""
   SELECT id,name FROM foods WHERE active=true ORDER BY name LIMIT 500
   """,Map.of());
  return Map.of(
   "actionTypes",List.of(
    Map.of("type","APPLY_WORKOUT_EXERCISE_SUBSTITUTION","label","Substituir exercício","domain","WORKOUT"),
    Map.of("type","APPLY_NUTRITION_FOOD_SUBSTITUTION","label","Substituir alimento","domain","NUTRITION"),
    Map.of("type","MARK_RECOMMENDATION_APPLIED","label","Marcar recomendação como aplicada","domain","REVIEW"),
    Map.of("type","OPEN_FOR_MANUAL_APPLICATION","label","Abrir para aplicação manual","domain","REVIEW")
   ),
   "workoutItems",workoutItems,
   "exercises",exercises,
   "mealItems",mealItems,
   "foods",foods
  );
 }
 public Map<String,Object> federatedCatalog(String clientId){
  if(clientId==null||clientId.isBlank())throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.INVALID_REQUEST);
  List<Map<String,Object>> workoutItems=jdbc.queryForList("""
   SELECT wpe.id, wpe.exercise_id AS source_exercise_id, se.name AS source_exercise_name,
          wp.id AS workout_plan_id, wp.name AS workout_plan_name
   FROM workout_plan_exercises wpe
   JOIN exercises se ON se.id=wpe.exercise_id
   JOIN workout_plans wp ON wp.id=wpe.workout_plan_id
   JOIN client_workout_plans cwp ON cwp.workout_plan_id=wp.id
   WHERE cwp.client_id=:client AND se.active=true
   ORDER BY wp.name,wpe.position LIMIT 200
   """,Map.of("client",clientId));
  List<Map<String,Object>> exercises=jdbc.queryForList("SELECT id,name FROM exercises WHERE active=true ORDER BY name LIMIT 300",Map.of());
  List<Map<String,Object>> mealItems=jdbc.queryForList("""
   SELECT mf.id, mf.food_id AS source_food_id, sf.name AS source_food_name,
          mp.id AS meal_plan_id, mp.plan_date
   FROM meal_foods mf JOIN meals m ON m.id=mf.meal_id JOIN meal_plans mp ON mp.id=m.meal_plan_id
   JOIN foods sf ON sf.id=mf.food_id WHERE mp.client_id=:client AND sf.active=true
   ORDER BY mp.plan_date DESC LIMIT 300
   """,Map.of("client",clientId));
  List<Map<String,Object>> foods=jdbc.queryForList("SELECT id,name FROM foods WHERE active=true ORDER BY name LIMIT 500",Map.of());
  return Map.of("source","fitness","contractVersion","1.1","actionTypes",List.of(
    Map.of("type","APPLY_WORKOUT_EXERCISE_SUBSTITUTION","domain","WORKOUT","requiresConfirmation",true),
    Map.of("type","APPLY_NUTRITION_FOOD_SUBSTITUTION","domain","NUTRITION","requiresConfirmation",true),
    Map.of("type","MARK_RECOMMENDATION_APPLIED","domain","REVIEW","requiresConfirmation",true),
    Map.of("type","OPEN_FOR_MANUAL_APPLICATION","domain","REVIEW","requiresConfirmation",true)
  ),"workoutItems",workoutItems,"exercises",exercises,"mealItems",mealItems,"foods",foods);
 }

 @Transactional(readOnly=true) public List<Map<String,Object>> list(UserPrincipal p,String clientId,String status){assertAccess(clientId);return jdbc.queryForList("SELECT * FROM ai_action_registry WHERE client_id=:client AND (:status IS NULL OR status=:status) ORDER BY created_date DESC LIMIT 100",new MapSqlParameterSource().addValue("client",clientId).addValue("status",status==null||status.isBlank()?null:status.toUpperCase(Locale.ROOT)));}
 private Map<String,Object> get(String id){return jdbc.queryForMap("SELECT * FROM ai_action_registry WHERE id=:id",Map.of("id",id));}
 private void assertAccess(String c){if(SecurityUtils.isAdmin())return;if(SecurityUtils.isTrainer()&&access.hasOperationalAccess(SecurityUtils.getCurrentUserId(),c))return;throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.FORBIDDEN_ACCESS);}
 private String required(String s){if(s==null||s.isBlank())throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.INVALID_REQUEST);return s.trim();}
}
