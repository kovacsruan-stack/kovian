package com.dev.quikkkk.modules.ai.service;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.user.service.TrainerClientAccessPolicy;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class AIRecommendationApprovalService {
 private final NamedParameterJdbcTemplate jdbc;
 private final TrainerClientAccessPolicy access;
 private final KnowledgeSafetyService safety;

 public AIRecommendationApprovalService(NamedParameterJdbcTemplate jdbc,TrainerClientAccessPolicy access){
  this(jdbc,access,null);
 }

 @org.springframework.beans.factory.annotation.Autowired
 public AIRecommendationApprovalService(NamedParameterJdbcTemplate jdbc,TrainerClientAccessPolicy access,KnowledgeSafetyService safety){
  this.jdbc=jdbc;
  this.access=access;
  this.safety=safety;
 }

 @Transactional
 public Map<String,Object> create(UserPrincipal p,String clientId,String type,String title,String content,String evidence,String generationId){
  assertAccess(clientId);
  String id=UUID.randomUUID().toString();
  jdbc.update("""
   INSERT INTO ai_recommendation_reviews(
     id,client_id,recommendation_type,title,content,evidence_context,source_generation_id,status
   ) VALUES(:id,:client,:type,:title,:content,:evidence,:generation,'PENDING')
   """,
   new MapSqlParameterSource()
    .addValue("id",id)
    .addValue("client",clientId)
    .addValue("type",required(type))
    .addValue("title",required(title))
    .addValue("content",required(content))
    .addValue("evidence",evidence)
    .addValue("generation",generationId));
  return get(p,id);
 }

 @Transactional(readOnly=true)
 public List<Map<String,Object>> list(UserPrincipal p,String clientId,String status){
  assertAccess(clientId);
  String st=blank(status);
  return jdbc.queryForList("""
   SELECT id,client_id,recommendation_type,title,content,evidence_context,source_generation_id,status,
          reviewer_user_id,reviewer_note,reviewed_date,publication_id,published_by,published_date,created_date
   FROM ai_recommendation_reviews
   WHERE client_id=:client AND (:status IS NULL OR status=:status)
   ORDER BY created_date DESC LIMIT 100
   """,
   new MapSqlParameterSource().addValue("client",clientId).addValue("status",st));
 }

 @Transactional
 public Map<String,Object> review(UserPrincipal p,String id,String status,String note){
  Map<String,Object> rec=jdbc.queryForMap("SELECT * FROM ai_recommendation_reviews WHERE id=:id",Map.of("id",id));
  String client=String.valueOf(rec.get("client_id"));
  assertAccess(client);

  String normalized=status==null?"" : status.trim().toUpperCase(Locale.ROOT);
  if(!Set.of("APPROVED","REJECTED","CHANGES_REQUESTED").contains(normalized))
   throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.INVALID_REQUEST);

  if("CHANGES_REQUESTED".equals(normalized) && (note==null || note.isBlank()))
   throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.INVALID_REQUEST);

  int updated=jdbc.update("""
   UPDATE ai_recommendation_reviews
   SET status=:status,reviewer_user_id=:reviewer,reviewer_note=:note,reviewed_date=:date
   WHERE id=:id AND status='PENDING' AND publication_id IS NULL
   """,
   new MapSqlParameterSource()
    .addValue("status",normalized)
    .addValue("reviewer",p.id())
    .addValue("note",note)
    .addValue("date",LocalDateTime.now())
    .addValue("id",id));

  if(updated!=1) throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.INVALID_REQUEST);

  if("APPROVED".equals(normalized) && "AI_WORKOUT_PROGRAM".equals(rec.get("recommendation_type"))){
   KnowledgeSafetyService.CurrentStudentSafety context=safety.evaluateCurrentStudent(client);
   KnowledgeSafetyService.SafetyDecision decision=safety.decideForWorkoutGeneration(context.condition(),context.population(),context.age());
   safety.auditDecision(client,p.id(),"AI_PROGRAM_APPROVAL",context.condition(),context.population(),context.age(),decision);
   if(decision.blockGeneration()){
    throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.INVALID_REQUEST);
   }
   persistSafetySnapshot(id,client,p.id(),context,decision,String.valueOf(rec.get("content")));
  }

  return get(p,id);
 }

 private void persistSafetySnapshot(String reviewId,String clientId,String userId,
     KnowledgeSafetyService.CurrentStudentSafety context,
     KnowledgeSafetyService.SafetyDecision decision,String content){
  jdbc.update("""
   INSERT INTO ai_program_publication_safety_snapshots(
     id,review_id,client_id,user_id,phase,decision_type,blocked,referral_required,
     critical_or_stop,matched_rule_count,condition_context,population_context,age_context,
     recommendation_hash,safety_hash,audit_context
   ) VALUES(
     :id,:review,:client,:user,:phase,:type,:blocked,:referral,:critical,:matched,
     :condition,:population,:age,:recommendationHash,:safetyHash,:audit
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
    .addValue("id",UUID.randomUUID().toString())
    .addValue("review",reviewId).addValue("client",clientId).addValue("user",userId)
    .addValue("phase","APPROVAL").addValue("type","AI_PROGRAM_APPROVAL")
    .addValue("blocked",decision.blockGeneration()).addValue("referral",decision.referralRequired())
    .addValue("critical",decision.criticalOrStop()).addValue("matched",decision.matchedRuleCount())
    .addValue("condition",context.condition()).addValue("population",context.population()).addValue("age",context.age())
    .addValue("recommendationHash",sha256(content)).addValue("safetyHash",safetyHash(context,decision))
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

 private Map<String,Object> get(UserPrincipal p,String id){
  return jdbc.queryForMap("""
   SELECT id,client_id,recommendation_type,title,content,evidence_context,source_generation_id,status,
          reviewer_user_id,reviewer_note,reviewed_date,publication_id,published_by,published_date,created_date
   FROM ai_recommendation_reviews WHERE id=:id
   """,Map.of("id",id));
 }

 private void assertAccess(String clientId){
  if(SecurityUtils.isAdmin()) return;
  if(SecurityUtils.isTrainer() && access.hasOperationalAccess(SecurityUtils.getCurrentUserId(),clientId)) return;
  throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.FORBIDDEN_ACCESS);
 }

 private String required(String s){
  if(s==null||s.isBlank()) throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.INVALID_REQUEST);
  return s.trim();
 }

 private String blank(String s){
  return s==null||s.isBlank()?null:s.trim().toUpperCase(Locale.ROOT);
 }
}
