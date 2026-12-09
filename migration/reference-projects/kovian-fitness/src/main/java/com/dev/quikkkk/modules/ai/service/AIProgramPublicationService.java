package com.dev.quikkkk.modules.ai.service;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.user.service.TrainerClientAccessPolicy;
import com.dev.quikkkk.modules.user.repository.ITrainerProfileRepository;
import com.dev.quikkkk.modules.workout.entity.*;
import com.dev.quikkkk.modules.workout.enums.*;
import com.dev.quikkkk.modules.workout.repository.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AIProgramPublicationService {
 private final NamedParameterJdbcTemplate jdbc;
 private final ObjectMapper mapper;
 private final ITrainerProfileRepository trainers;
 private final IWorkoutPlanRepository plans;
 private final IWorkoutPlanNodeRepository nodes;
 private final IWorkoutPlanExerciseRepository planExercises;
 private final IExerciseRepository exercises;
 private final TrainerClientAccessPolicy access;
 private final KnowledgeSafetyService safety;
 private final AIProgramGovernanceService governance;

 @Transactional(readOnly=true)
 public Map<String,Object> safetySnapshot(UserPrincipal principal,String reviewId){
  Map<String,Object> review=jdbc.queryForMap("""
   SELECT client_id FROM ai_recommendation_reviews WHERE id=:id
   """,Map.of("id",reviewId));
  String clientId=String.valueOf(review.get("client_id"));
  assertAccess(clientId);
  List<Map<String,Object>> snapshots=jdbc.queryForList("""
   SELECT id,review_id,client_id,user_id,phase,decision_type,blocked,referral_required,
          critical_or_stop,matched_rule_count,condition_context,population_context,age_context,
          recommendation_hash,safety_hash,audit_context,created_date
   FROM ai_program_publication_safety_snapshots
   WHERE review_id=:review
   ORDER BY CASE phase WHEN 'PUBLICATION' THEN 0 ELSE 1 END,created_date DESC
   """,Map.of("review",reviewId));
  return Map.of("reviewId",reviewId,"snapshots",snapshots);
 }

 @Transactional
 public Map<String,Object> publish(UserPrincipal principal, String reviewId) {
  Map<String,Object> review=jdbc.queryForMap("""
   SELECT id,client_id,status,recommendation_type,content,publication_id
   FROM ai_recommendation_reviews
   WHERE id=:id
   FOR UPDATE
   """,Map.of("id",reviewId));

  String clientId=String.valueOf(review.get("client_id"));
  assertAccess(clientId);

  if(!"APPROVED".equals(review.get("status"))
      || review.get("publication_id")!=null
      || !"AI_WORKOUT_PROGRAM".equals(review.get("recommendation_type"))) {
   throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.INVALID_REQUEST);
  }

  String recommendationContent=String.valueOf(review.get("content"));
  JsonNode root=parseAndValidate(recommendationContent);
  String user=principal != null && principal.id()!=null ? principal.id() : SecurityUtils.getCurrentUserId();

  KnowledgeSafetyService.CurrentStudentSafety currentSafety=safety.evaluateCurrentStudent(clientId);
  var safetyDecision=safety.decideForWorkoutGeneration(
      currentSafety.condition(),
      currentSafety.population(),
      currentSafety.age()
  );
  safety.auditDecision(
      clientId,
      user,
      "AI_PROGRAM_PUBLICATION_RECHECK",
      currentSafety.condition(),
      currentSafety.population(),
      currentSafety.age(),
      safetyDecision
  );

  if(safetyDecision.blockGeneration()){
    throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.INVALID_REQUEST);
  }

  Map<String,Object> approvalSnapshot=loadApprovalSafetySnapshot(reviewId);
  String currentSafetyHash=safetyHash(currentSafety,safetyDecision);
  if(!currentSafetyHash.equals(String.valueOf(approvalSnapshot.get("safety_hash")))
      || !sha256(recommendationContent).equals(String.valueOf(approvalSnapshot.get("recommendation_hash")))){
    throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.INVALID_REQUEST);
  }

  persistPublicationSafetySnapshot(
      reviewId,
      clientId,
      user,
      currentSafety,
      safetyDecision,
      sha256(recommendationContent),
      currentSafetyHash
  );
  var trainer=trainers.findTrainerProfileByUserId(user)
      .orElseThrow(()->new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.TRAINER_PROFILE_NOT_FOUND));

  String planId=UUID.randomUUID().toString();
  WorkoutPlan plan=new WorkoutPlan();
  plan.setId(planId);
  plan.setName(text(root,"name","Programa IA - revisão publicada"));
  plan.setDescription(text(root,"description","Programa gerado com assistência de IA e aprovado por profissional."));
  plan.setDifficultyLevel(enumValue(DifficultyLevel.class,text(root,"level","INTERMEDIATE"),DifficultyLevel.INTERMEDIATE));
  plan.setDurationWeeks(root.path("durationWeeks").asInt(1));
  plan.setSessionsPerWeek(root.path("sessionsPerWeek").asInt(1));
  plan.setActive(false);
  plan.setTemplate(true);
  plan.setTrainer(trainer);
  plan.setCreatedBy(user);
  plans.save(plan);

  JsonNode sessions=root.path("sessions");
  int duration=Math.max(1,root.path("durationWeeks").asInt(1));
  int sessionsPerWeek=Math.max(1,root.path("sessionsPerWeek").asInt(sessions.size()));
  if(!sessions.isArray()||sessions.isEmpty()) throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.INVALID_REQUEST);
  if(sessionsPerWeek>sessions.size()) throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.INVALID_REQUEST);

  int weekLimit=Math.min(duration,52);
  for(int week=1; week<=weekLimit; week++){
   WorkoutPlanNode meso=new WorkoutPlanNode();
   meso.setId(UUID.randomUUID().toString());
   meso.setWorkoutPlan(plan);
   meso.setNodeType(WorkoutPlanNodeType.MESOCYCLE);
   meso.setName("Mesociclo "+week);
   meso.setDescription("Estrutura gerada com assistência de IA.");
   meso.setOrderIndex(week-1);
   meso.setWeekNumber(week);
   meso.setCreatedBy(user);
   nodes.save(meso);

   WorkoutPlanNode weekNode=new WorkoutPlanNode();
   weekNode.setId(UUID.randomUUID().toString());
   weekNode.setWorkoutPlan(plan);
   weekNode.setParent(meso);
   weekNode.setNodeType(WorkoutPlanNodeType.WEEK);
   weekNode.setName("Semana "+week);
   weekNode.setDescription("Semana "+week+" do programa.");
   weekNode.setOrderIndex(0);
   weekNode.setWeekNumber(week);
   weekNode.setCreatedBy(user);
   nodes.save(weekNode);

   for(int sessionIndex=0; sessionIndex<sessionsPerWeek; sessionIndex++){
    JsonNode s=sessions.get(sessionIndex);
    int sessionNumber=sessionIndex+1;
    WorkoutPlanNode sessionNode=new WorkoutPlanNode();
    sessionNode.setId(UUID.randomUUID().toString());
    sessionNode.setWorkoutPlan(plan);
    sessionNode.setParent(weekNode);
    sessionNode.setNodeType(WorkoutPlanNodeType.SESSION);
    sessionNode.setName(text(s,"name","Sessão "+sessionNumber));
    sessionNode.setDescription(text(s,"description",""));
    sessionNode.setOrderIndex(sessionIndex);
    sessionNode.setWeekNumber(week);
    sessionNode.setSessionNumber(sessionNumber);
    sessionNode.setCreatedBy(user);
    nodes.save(sessionNode);

    JsonNode exs=s.path("exercises");
    int order=0;
    if(!exs.isArray()) continue;
    for(JsonNode e:exs){
     String name=text(e,"name","");
     if(name.isBlank()) continue;
     Exercise ex=findExercise(name);
     WorkoutPlanExercise w=new WorkoutPlanExercise();
     w.setId(UUID.randomUUID().toString());
     w.setWorkoutPlan(plan);
     w.setExercise(ex);
     w.setStructureNode(sessionNode);
     w.setDayNumber(sessionNumber);
     w.setOrderIndex(order++);
     w.setSets(intOrNull(e,"sets"));
     w.setReps(intOrNull(e,"reps"));
     w.setMinReps(intOrNull(e,"minReps"));
     w.setMaxReps(intOrNull(e,"maxReps"));
     w.setRestSeconds(intOrNull(e,"restSeconds"));
     w.setTargetLoadKg(decimalOrNull(e,"targetLoadKg"));
     w.setTargetRpe(decimalOrNull(e,"targetRpe"));
     w.setTargetRir(intOrNull(e,"targetRir"));
     w.setNotes(text(e,"notes",""));
     w.setProgressionStrategy(enumValue(ProgressionStrategy.class,text(e,"progressionStrategy","NONE"),ProgressionStrategy.NONE));
     w.setTechnique(enumValue(TrainingTechnique.class,text(e,"technique","NONE"),TrainingTechnique.NONE));
     w.setCreatedBy(user);
     planExercises.save(w);
    }
   }
  }

  int updated=jdbc.update("""
   UPDATE ai_recommendation_reviews
   SET publication_id=:pub,published_by=:user,published_date=:date
   WHERE id=:id AND status='APPROVED' AND publication_id IS NULL
   """,new MapSqlParameterSource()
    .addValue("pub",planId)
    .addValue("user",user)
    .addValue("date",LocalDateTime.now())
    .addValue("id",reviewId));
  if(updated!=1) throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.INVALID_REQUEST);

  String planHash=governance.fingerprintPlan(planId);
  jdbc.update("UPDATE ai_program_publication_safety_snapshots SET plan_hash=:planHash WHERE review_id=:review AND phase='PUBLICATION'",
      new MapSqlParameterSource().addValue("planHash",planHash).addValue("review",reviewId));

  return Map.of("published",true,"reviewId",reviewId,"workoutPlanId",planId,"active",false,
      "message","Programa publicado como plano inativo para revisão final.");
 }

 private Map<String,Object> loadApprovalSafetySnapshot(String reviewId){
  try{
   return jdbc.queryForMap("""
    SELECT safety_hash,recommendation_hash,blocked,plan_hash
    FROM ai_program_publication_safety_snapshots
    WHERE review_id=:review AND phase='APPROVAL'
    """,Map.of("review",reviewId));
  }catch(org.springframework.dao.EmptyResultDataAccessException e){
   throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.INVALID_REQUEST);
  }
 }

 private void persistPublicationSafetySnapshot(
     String reviewId,String clientId,String user,
     KnowledgeSafetyService.CurrentStudentSafety context,
     KnowledgeSafetyService.SafetyDecision decision,
     String recommendationHash,String safetyHash) {
  jdbc.update("""
   INSERT INTO ai_program_publication_safety_snapshots(
     id,review_id,client_id,user_id,phase,decision_type,blocked,referral_required,
     critical_or_stop,matched_rule_count,condition_context,population_context,
     age_context,recommendation_hash,safety_hash,plan_hash,audit_context
   ) VALUES(
     :id,:review,:client,:user,:phase,:type,:blocked,:referral,:critical,:matched,
     :condition,:population,:age,:hash,:safetyHash,:planHash,:audit
   )
   ON CONFLICT(review_id,phase) DO UPDATE SET
     user_id=EXCLUDED.user_id,
     blocked=EXCLUDED.blocked,
     referral_required=EXCLUDED.referral_required,
     critical_or_stop=EXCLUDED.critical_or_stop,
     matched_rule_count=EXCLUDED.matched_rule_count,
     condition_context=EXCLUDED.condition_context,
     population_context=EXCLUDED.population_context,
     age_context=EXCLUDED.age_context,
     recommendation_hash=EXCLUDED.recommendation_hash,
     safety_hash=EXCLUDED.safety_hash,
     audit_context=EXCLUDED.audit_context,
     created_date=CURRENT_TIMESTAMP
   """,
   new MapSqlParameterSource()
    .addValue("id",UUID.randomUUID().toString()).addValue("review",reviewId)
    .addValue("client",clientId).addValue("user",user).addValue("phase","PUBLICATION")
    .addValue("type","AI_PROGRAM_PUBLICATION").addValue("blocked",decision.blockGeneration())
    .addValue("referral",decision.referralRequired()).addValue("critical",decision.criticalOrStop())
    .addValue("matched",decision.matchedRuleCount()).addValue("condition",context.condition())
    .addValue("population",context.population()).addValue("age",context.age())
    .addValue("hash",recommendationHash).addValue("safetyHash",safetyHash).addValue("planHash",null)
    .addValue("audit",decision.auditContext()));
 }

 private String safetyHash(KnowledgeSafetyService.CurrentStudentSafety context,KnowledgeSafetyService.SafetyDecision decision){
  return sha256(String.valueOf(context.condition())+"|"+context.population()+"|"+context.age()+"|"+decision.auditContext());
 }

 private String sha256(String value){
  try{
   var digest=java.security.MessageDigest.getInstance("SHA-256");
   byte[] bytes=digest.digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
   StringBuilder out=new StringBuilder();
   for(byte b:bytes) out.append(String.format("%02x",b));
   return out.toString();
  }catch(java.security.NoSuchAlgorithmException e){throw new IllegalStateException("SHA-256 unavailable",e);}
 }

 private void assertAccess(String clientId){
  if(SecurityUtils.isAdmin()) return;
  if(SecurityUtils.isTrainer() && access.hasOperationalAccess(SecurityUtils.getCurrentUserId(),clientId)) return;
  throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.FORBIDDEN_ACCESS);
 }

 private JsonNode parseAndValidate(String content){
  try{
   JsonNode r=mapper.readTree(content);
   if(!r.isObject()||!r.path("sessions").isArray()||r.path("sessions").isEmpty()) throw new Exception();
   int duration=r.path("durationWeeks").asInt(0);
   int sessionsPerWeek=r.path("sessionsPerWeek").asInt(0);
   if(duration<1||duration>52||sessionsPerWeek<1||sessionsPerWeek>7||sessionsPerWeek>r.path("sessions").size()) throw new Exception();
   for(JsonNode session:r.path("sessions")){
    if(!session.isObject()||!session.path("exercises").isArray()) throw new Exception();
    for(JsonNode exercise:session.path("exercises")){
     if(exercise.path("name").asText("").isBlank()) throw new Exception();
     int min=exercise.path("minReps").asInt(0);
     int max=exercise.path("maxReps").asInt(min);
     if(min<0||max<min||max>100) throw new Exception();
     int sets=exercise.path("sets").asInt(0);
     if(sets<0||sets>100) throw new Exception();
     int rest=exercise.path("restSeconds").asInt(0);
     if(rest<0||rest>3600) throw new Exception();
     if(exercise.has("targetRpe") && !exercise.path("targetRpe").isNull() &&
        (exercise.path("targetRpe").asDouble(-1)<0 || exercise.path("targetRpe").asDouble(-1)>10)) throw new Exception();
     if(exercise.has("targetRir") && !exercise.path("targetRir").isNull() &&
        (exercise.path("targetRir").asInt(-1)<0 || exercise.path("targetRir").asInt(-1)>10)) throw new Exception();
    }
   }
   return r;
  }catch(Exception e){
   throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.INVALID_REQUEST);
  }
 }

 private Exercise findExercise(String name){
  return exercises.findByExactNameWithoutExternalSource(name).orElseGet(()->
   exercises.findAllByActiveTrue(org.springframework.data.domain.Sort.by("createdDate"))
    .stream().filter(e->e.getName().equalsIgnoreCase(name)).findFirst()
    .orElseThrow(()->new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.EXERCISE_NOT_FOUND)));
 }

 private String text(JsonNode n,String key,String d){return n.path(key).isMissingNode()||n.path(key).isNull()?d:n.path(key).asText(d);}
 private Integer intOrNull(JsonNode n,String k){return n.path(k).isNumber()?n.path(k).asInt():null;}
 private BigDecimal decimalOrNull(JsonNode n,String k){return n.path(k).isNumber()?n.path(k).decimalValue():null;}
 private <T extends Enum<T>> T enumValue(Class<T> c,String v,T d){try{return Enum.valueOf(c,v.toUpperCase(Locale.ROOT));}catch(Exception e){return d;}}
}
