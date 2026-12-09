package com.dev.quikkkk.modules.ai.service;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.ai.dto.AIInsightResponse;
import com.dev.quikkkk.modules.user.service.TrainerClientAccessPolicy;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
public class AIRecommendationService {
 private final NamedParameterJdbcTemplate jdbc;
 private final TrainerClientAccessPolicy access;
 private final InternalAIService ai;
 private final KnowledgeRetrievalService knowledge;
 private final StudentContextService studentContext;
 private final KnowledgeSafetyService safety;
 private final AIRecommendationApprovalService approvals;
 public AIRecommendationService(NamedParameterJdbcTemplate jdbc,TrainerClientAccessPolicy access,InternalAIService ai,KnowledgeRetrievalService knowledge,StudentContextService studentContext,KnowledgeSafetyService safety,AIRecommendationApprovalService approvals){this.jdbc=jdbc;this.access=access;this.ai=ai;this.knowledge=knowledge;this.studentContext=studentContext;this.safety=safety;this.approvals=approvals;}

 @Transactional(readOnly=true)
 public Map<String,Object> context(UserPrincipal p,String clientId){
  assertAccess(clientId);
  return studentContext.build(p,clientId);
 }

 public AIInsightResponse recommend(UserPrincipal p,String clientId,String focus){
  Map<String,Object> ctx=context(p,clientId);
  String evidence=knowledge.buildEvidenceContext(safe(focus),null,safe(focus),null,null);
  Integer age=studentAge(ctx);
  String population=studentPopulation(ctx);
  String condition=studentCondition(ctx);
  var safetyDecision=safety.decideForWorkoutGeneration(condition,population,age);
  safety.auditDecision(clientId,SecurityUtils.getCurrentUserId(),"AI_STUDENT_RECOMMENDATION",condition,population,age,safetyDecision);
  if(safetyDecision.blockGeneration()){
   return AIInsightResponse.builder()
     .type("student_recommendation")
     .title("Recomendações 360°")
     .content(safetyDecision.message())
     .generatedByAI(false)
     .build();
  }
  String safetyContext=safety.buildSafetyContext(condition,population,age);
  String prompt="Analise o contexto 360 real abaixo de um aluno de treinamento. Gere recomendações para revisão humana, priorizando sinais derivados de execução concluída, aderência, feedback, check-ins, avaliação, nutrição, metas e alertas. "
    +"Organize em: prioridades, treino, recuperação, adesão, relacionamento e próximos passos. "
    +"Não diagnostique, não prescreva tratamento, não invente dados, não altere registros e não transforme correlação em causalidade. "
    +"Se os dados forem insuficientes, diga explicitamente. Foco="+safe(focus)+". Contexto="+ctx
    +"\\nEVIDÊNCIAS="+evidence+"\\nSEGURANÇA="+safetyContext;
  AIInsightResponse result=ai.generateForRecommendation("student_recommendation","Recomendações 360°",prompt,clientId);
  if(result.isGeneratedByAI()){
   Map<String,Object> review=approvals.create(p,clientId,"STUDENT_RECOMMENDATION",result.getTitle(),result.getContent(),evidence,null);
   result.setReviewId(String.valueOf(review.get("id"))); result.setReviewStatus("PENDING");
  }
  return result;
 }

 public List<Map<String,Object>> deterministic(UserPrincipal p,String clientId){
  Map<String,Object> ctx=context(p,clientId);
  List<Map<String,Object>> out=new ArrayList<>();
  List<Map<String,Object>> alerts=(List<Map<String,Object>>)ctx.get("safetySignals");
  if(!alerts.isEmpty()) out.add(item("RETENTION","Revisar alertas de retenção","Existem alertas abertos que merecem revisão humana."));
  List<Map<String,Object>> executions=(List<Map<String,Object>>)ctx.get("executionHistory");
  List<Map<String,Object>> assignments=(List<Map<String,Object>>)ctx.get("activeAssignments");
  if(!assignments.isEmpty() && executions.isEmpty())
    out.add(item("ADHERENCE","Revisar início do programa","Há atribuição ativa sem execução concluída registrada nos últimos 180 dias."));
  if(!executions.isEmpty()){
   Map<String,Object> latest=executions.get(0);
   Number rating=(Number)latest.get("feedback_rating");
   Number rpe=(Number)latest.get("average_rpe");
   if(rating!=null && rating.doubleValue()<=2)
    out.add(item("FEEDBACK","Revisar último treino","A última execução concluída recebeu avaliação baixa e requer revisão humana."));
   if(rpe!=null && rpe.doubleValue()>=9)
    out.add(item("LOAD","Revisar demanda","A última execução apresenta RPE médio elevado; revisar contexto antes de alterar a prescrição."));
  }
  List<Map<String,Object>> checkins=(List<Map<String,Object>>)ctx.get("checkins");
  if(!checkins.isEmpty()){
   Map<String,Object> latestCheckin=checkins.get(0);
   Number energy=(Number)latestCheckin.get("energy");
   Number sleep=(Number)latestCheckin.get("sleep_quality");
   if((energy!=null&&energy.doubleValue()<=2)||(sleep!=null&&sleep.doubleValue()<=2))
    out.add(item("RECOVERY","Revisar recuperação","O check-in mais recente apresenta sinal baixo de energia ou sono."));
  }
  if(out.isEmpty()) out.add(item("REVIEW","Revisão geral","Não foi identificado um sinal operacional prioritário pelos critérios atuais."));
  return out;
 }
 private Integer studentAge(Map<String,Object> ctx){
  Object student=ctx.get("student");
  if(student instanceof Map<?,?> map && map.get("age") instanceof Number n) return n.intValue();
  return null;
 }
 private String studentPopulation(Map<String,Object> ctx){
  Object student=ctx.get("student");
  if(student instanceof Map<?,?> map){
   if(Boolean.TRUE.equals(map.get("minor"))) return "MINOR";
   Object age=map.get("age");
   if(age instanceof Number n && n.intValue()<18) return "MINOR";
   return "ADULT";
  }
  return "ADULT";
 }
 private String studentCondition(Map<String,Object> ctx){
  Object assessment=ctx.get("latestAssessment");
  if(!(assessment instanceof Map<?,?> map)) return null;
  List<String> parts=new ArrayList<>();
  addCondition(parts,map.get("anamnesis_notes"));
  addCondition(parts,map.get("posture_notes"));
  addCondition(parts,map.get("posture_front_notes"));
  addCondition(parts,map.get("posture_side_notes"));
  addCondition(parts,map.get("posture_back_notes"));
  addCondition(parts,map.get("neuromotor_notes"));
  return parts.isEmpty()?null:String.join(" | ",parts);
 }
 private void addCondition(List<String> parts,Object value){
  if(value!=null && !String.valueOf(value).isBlank()) parts.add(String.valueOf(value).trim());
 }
 private Map<String,Object> item(String type,String title,String reason){return Map.of("type",type,"title",title,"reason",reason,"requiresHumanReview",true);}
 private void assertAccess(String clientId){if(SecurityUtils.isAdmin())return;if(!SecurityUtils.isTrainer()||!access.hasOperationalAccess(SecurityUtils.getCurrentUserId(),clientId))throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.FORBIDDEN_ACCESS);}
 private String safe(String s){if(s==null||s.isBlank())return "não informado";String v=s.trim();return v.length()>500?v.substring(0,500):v;}
}
