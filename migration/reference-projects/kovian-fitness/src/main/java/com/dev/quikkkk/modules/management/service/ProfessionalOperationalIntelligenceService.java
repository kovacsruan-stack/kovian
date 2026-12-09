package com.dev.quikkkk.modules.management.service;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.modules.management.entity.ProfessionalStudentOperationalRecommendation;
import com.dev.quikkkk.modules.management.repository.IProfessionalStudentOperationalRecommendationRepository;
import com.dev.quikkkk.modules.user.repository.IClientProfileRepository;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

import static com.dev.quikkkk.core.enums.ErrorCode.CLIENT_PROFILE_NOT_FOUND;

@Service @RequiredArgsConstructor
public class ProfessionalOperationalIntelligenceService {
 private final IClientProfileRepository clients;
 private final Student360AttentionService attentionService;
 private final Student360PerformanceService performanceService;
 private final IProfessionalStudentOperationalRecommendationRepository recommendations;
 private final MeterRegistry metrics;

 @Transactional
 public OperationalRecommendation generate(String clientId){
  clients.findWithUserById(clientId).orElseThrow(()->new BusinessException(CLIENT_PROFILE_NOT_FOUND));
  var attention=attentionService.getSummary(clientId);
  var performance=performanceService.getSummary(clientId,90);
  int score=score(attention.items());
  if("DOWN".equals(performance.trend())) score=Math.min(100,score+20);
  String priority=score>=70?"URGENT":score>=45?"HIGH":score>=20?"MEDIUM":"LOW";
  var existing=recommendations.findFirstByClientIdAndStatusOrderByGeneratedDateDesc(clientId,"OPEN");
  var previous=recommendations.findByClientIdOrderByGeneratedDateDesc(clientId).stream().findFirst().orElse(null);
  if(score==0) return existing.map(this::toResponse).orElse(new OperationalRecommendation(clientId,0,"LOW","Acompanhamento estável","Nenhum sinal operacional relevante foi identificado no contexto atual.",List.of(),null));
  var top=attention.items().stream().sorted(Comparator.comparingInt((Student360AttentionService.AttentionItem i)->severity(i.severity())).reversed()).findFirst().orElse(null);
  String title=top==null?"Revisar acompanhamento":"Priorizar: "+top.title();
  String explanation=explain(attention.items(),priority);
  List<Signal> signals=new ArrayList<>(attention.items().stream().map(i->new Signal(i.code(),i.title(),i.severity(),i.suggestedAction())).toList());
  if("DOWN".equals(performance.trend())) signals.add(new Signal("PERFORMANCE_TREND_DOWN","Tendência de desempenho em queda","MEDIUM","Revisar histórico recente antes de alterar a prescrição."));
  String fingerprint=fingerprint(signals);
  String json=signals.stream().map(s->"{\"code\":\""+escape(s.code())+"\",\"severity\":\""+escape(s.severity())+"\",\"title\":\""+escape(s.title())+"\"}").collect(java.util.stream.Collectors.joining(",", "[", "]"));
  ProfessionalStudentOperationalRecommendation r=existing.orElseGet(ProfessionalStudentOperationalRecommendation::new);
  r.setClientId(clientId);r.setScore(score);r.setSignalFingerprint(fingerprint);r.setPreviousScore(previous!=null && previous.getGeneratedDate().isBefore(LocalDateTime.now().minusMinutes(5))?previous.getScore():null);r.setScoreDelta(r.getPreviousScore()==null?null:score-r.getPreviousScore());r.setPriority(priority);r.setTitle(title);r.setExplanation(explanation);r.setSignalsJson(json);r.setStatus("OPEN");r.setGeneratedDate(LocalDateTime.now());
  var saved=recommendations.save(r);metrics.counter("professional.operational.recommendations.generated","priority",priority).increment();
  return toResponse(saved);
 }

 private int score(List<Student360AttentionService.AttentionItem> items){int raw=items.stream().mapToInt(i->switch(i.severity()){case "HIGH"->35;case "MEDIUM"->20;default->8;}).sum();return Math.min(100,raw);}
 private int severity(String s){return switch(s){case "HIGH"->3;case "MEDIUM"->2;default->1;};}
 private String explain(List<Student360AttentionService.AttentionItem> items,String priority){return "Prioridade "+priority+" calculada a partir de "+items.size()+" sinal(is) do Student 360. A pontuação organiza a fila de trabalho; não representa diagnóstico nem executa ações automaticamente.";}
 private String escape(String v){return v==null?"":v.replace("\\","\\\\").replace("\"","\\\"");}

 @Transactional(readOnly=true)
 public OperationalQueue queue(int limit){int safe=Math.max(1,Math.min(limit,50));return new OperationalQueue(recommendations.findByStatusOrderByScoreDescGeneratedDateDesc("OPEN",org.springframework.data.domain.PageRequest.of(0,safe)).getContent().stream().map(this::toResponse).toList());}
 @Transactional(readOnly=true)
 public List<OperationalRecommendation> history(String clientId){clients.findWithUserById(clientId).orElseThrow(()->new BusinessException(CLIENT_PROFILE_NOT_FOUND));return recommendations.findByClientIdOrderByGeneratedDateDesc(clientId).stream().map(this::toResponse).toList();}

 @Transactional
 public OperationalRecommendation feedbackForClient(String clientId,String id,String feedback,String note){var r=recommendations.findById(id).orElseThrow(()->new IllegalArgumentException("Recomendação não encontrada"));if(!clientId.equals(r.getClientId()))throw new IllegalArgumentException("Recomendação não pertence ao aluno informado");return applyFeedback(r,feedback,note);}
 @Transactional public OperationalRecommendation feedback(String id,String feedback,String note){var r=recommendations.findById(id).orElseThrow(()->new IllegalArgumentException("Recomendação não encontrada"));return applyFeedback(r,feedback,note);}
 private OperationalRecommendation applyFeedback(ProfessionalStudentOperationalRecommendation r,String feedback,String note){
  if(!Set.of("ACCEPTED","REJECTED","NOT_APPLICABLE").contains(feedback))throw new IllegalArgumentException("Feedback inválido");
  r.setProfessionalFeedback(feedback);r.setFeedbackNote(note);r.setStatus("REVIEWED");r.setDecisionDate(LocalDateTime.now());if("ACCEPTED".equals(feedback))r.setActedAt(LocalDateTime.now());
  var saved=recommendations.save(r);metrics.counter("professional.operational.recommendations.feedback","feedback",feedback).increment();return toResponse(saved);
 }

 public record OperationalQueue(List<OperationalRecommendation> items){}
 public record SignalEffectiveness(String fingerprint,long accepted,long rejected,long total,double acceptanceRate){}
 public record LearningAnalytics(int days,List<SignalEffectiveness> signals){}
 @Transactional(readOnly=true) public LearningAnalytics learning(int days){int safe=Math.max(1,Math.min(days,365));var rows=recommendations.aggregateFeedbackBySignal(LocalDateTime.now().minusDays(safe));Map<String,long[]> map=new LinkedHashMap<>();for(Object[] row:rows){long[] counts=map.computeIfAbsent(String.valueOf(row[0]),k->new long[2]);if("ACCEPTED".equals(row[1]))counts[0]=((Number)row[2]).longValue();if("REJECTED".equals(row[1]))counts[1]=((Number)row[2]).longValue();}var out=map.entrySet().stream().map(e->{long a=e.getValue()[0],rej=e.getValue()[1],t=a+rej;return new SignalEffectiveness(e.getKey(),a,rej,t,t==0?0:Math.round(a*10000d/t)/100d);}).toList();return new LearningAnalytics(safe,out);}
 private String fingerprint(List<Signal> signals){try{String raw=signals.stream().map(s->s.code()+":"+s.severity()).sorted().collect(java.util.stream.Collectors.joining("|"));var md=MessageDigest.getInstance("SHA-256");byte[] b=md.digest(raw.getBytes(StandardCharsets.UTF_8));return java.util.HexFormat.of().formatHex(b).substring(0,64);}catch(Exception e){return Integer.toHexString(signals.hashCode());}}
 public record EffectivenessAnalytics(int days,long total,long accepted,long rejected,double acceptanceRate){}
 @Transactional(readOnly=true) public EffectivenessAnalytics effectiveness(int days){int safe=Math.max(1,Math.min(days,365));var since=LocalDateTime.now().minusDays(safe);long total=recommendations.countByGeneratedDateGreaterThanEqual(since);long accepted=recommendations.countByProfessionalFeedbackAndGeneratedDateGreaterThanEqual("ACCEPTED",since);long rejected=recommendations.countByProfessionalFeedbackAndGeneratedDateGreaterThanEqual("REJECTED",since);return new EffectivenessAnalytics(safe,total,accepted,rejected,total==0?0:Math.round(accepted*10000d/total)/100d);}

 public record Signal(String code,String title,String severity,String suggestedAction){}
 public record OperationalRecommendation(String clientId,int score,String priority,String title,String explanation,List<Signal> signals,String recommendationId){}
 private OperationalRecommendation toResponse(ProfessionalStudentOperationalRecommendation r){return new OperationalRecommendation(r.getClientId(),r.getScore(),r.getPriority(),r.getTitle(),r.getExplanation(),parseSignals(r.getSignalsJson()),r.getId());}
 private List<Signal> parseSignals(String json){if(json==null||json.equals("[]"))return List.of();List<Signal> out=new ArrayList<>();for(String item:json.replace("[","").replace("]","").split("\\},\\{")){String x=item.replace("{","").replace("}","");String code=value(x,"code"),title=value(x,"title"),sev=value(x,"severity");if(code!=null)out.add(new Signal(code,title,sev,null));}return out;}
 private String value(String x,String key){for(String p:x.split(",")){String[] kv=p.split(":",2);if(kv.length==2&&kv[0].replace("\"","").trim().equals(key))return kv[1].replace("\"","").trim();}return null;}
}