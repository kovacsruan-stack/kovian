package com.dev.quikkkk.modules.assessment.service;

import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.ai.service.KnowledgeRetrievalService;
import com.dev.quikkkk.modules.ai.service.KnowledgeSafetyService;
import com.dev.quikkkk.modules.ai.service.StudentContextService;
import org.springframework.stereotype.Service;
import java.util.*;

@Service
public class AssessmentIntelligenceService {
 private final AssessmentProtocolService assessments; private final StudentContextService context; private final KnowledgeRetrievalService knowledge; private final KnowledgeSafetyService safety;
 public AssessmentIntelligenceService(AssessmentProtocolService assessments,StudentContextService context,KnowledgeRetrievalService knowledge,KnowledgeSafetyService safety){this.assessments=assessments;this.context=context;this.knowledge=knowledge;this.safety=safety;}
 public Map<String,Object> build(UserPrincipal p,String clientId){
  Map<String,Object> student=context.build(p,clientId); Map<String,Object> profile=(Map<String,Object>)student.getOrDefault("student",Map.of());
  Integer age=profile.get("age") instanceof Number n?n.intValue():null;
  List<Map<String,Object>> results=assessments.history(p,clientId);
  String query=results.stream().limit(8).map(r->String.valueOf(r.getOrDefault("test_name",""))).filter(s->!s.isBlank()).distinct().reduce((a,b)->a+" "+b).orElse("avaliação física");
  String population=age==null?null:(age<18?"adolescente":age>=60?"idoso":"adulto");
  List<Map<String,Object>> evidence=knowledge.retrieve(query,population,age,null,null,null,8);
  Map<String,Object> out=new LinkedHashMap<>(); out.put("clientId",clientId);out.put("profile",profile);out.put("results",results);out.put("knowledgeEvidence",evidence);out.put("safetyRules",safety.evaluate(null,population,age));out.put("humanReviewRequired",true);out.put("limitations",List.of("Resultados devem ser interpretados dentro do protocolo utilizado.","A camada de conhecimento não substitui avaliação profissional ou decisão clínica."));
  return out;
 }
}