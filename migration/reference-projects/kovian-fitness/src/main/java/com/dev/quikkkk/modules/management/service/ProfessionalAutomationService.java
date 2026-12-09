package com.dev.quikkkk.modules.management.service;
import com.dev.quikkkk.modules.management.entity.*;
import com.dev.quikkkk.modules.management.repository.*;
import com.dev.quikkkk.modules.user.repository.IClientProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.*;
import io.micrometer.core.instrument.MeterRegistry;

@Service
public class ProfessionalAutomationService {
 private final IProfessionalAutomationRuleRepository rules;
 private final IProfessionalAutomationExecutionRepository executions;
 private final IClientProfileRepository clients;
 private final ProfessionalNotificationService notifications;
 private final ProfessionalFollowUpService followUps;
 private final MeterRegistry metrics;
 private final Student360AttentionService attentionService;
 private final IProfessionalAutomationRuleAuditRepository ruleAudit;

 @org.springframework.beans.factory.annotation.Autowired
 public ProfessionalAutomationService(IProfessionalAutomationRuleRepository rules,IProfessionalAutomationExecutionRepository executions,IClientProfileRepository clients,ProfessionalNotificationService notifications,ProfessionalFollowUpService followUps,MeterRegistry metrics,Student360AttentionService attentionService,IProfessionalAutomationRuleAuditRepository ruleAudit){ this.rules=rules; this.executions=executions; this.clients=clients; this.notifications=notifications; this.followUps=followUps; this.metrics=metrics; this.attentionService=attentionService; this.ruleAudit=ruleAudit; }

 public ProfessionalAutomationService(IProfessionalAutomationRuleRepository rules,IProfessionalAutomationExecutionRepository executions,IClientProfileRepository clients,ProfessionalNotificationService notifications,ProfessionalFollowUpService followUps,MeterRegistry metrics){ this(rules,executions,clients,notifications,followUps,metrics,null,null); }

 @Transactional
 public int publish(String eventType,String referenceId,String clientId,String assignee,String actor){
  if(eventType==null||referenceId==null)return 0;
  var matched=rules.findByTriggerEventAndActiveTrueOrderByCreatedDateAsc(eventType); int count=0;
  metrics.counter("professional.automation.events","event",eventType).increment(); for(var rule:matched){ if(execute(rule,eventType,referenceId,clientId,assignee,actor))count++; }
  return count;
 }
 private boolean execute(ProfessionalAutomationRule rule,String eventType,String referenceId,String clientId,String assignee,String actor){
  String key="automation:"+rule.getId()+":"+eventType+":"+referenceId;
  if(executions.findByIdempotencyKey(key).isPresent()) return false;
  var client=clients.findById(clientId).orElse(null); if(client==null)return false;
  if(inQuietHours(rule)) { saveExecution(rule,eventType,referenceId,client,null,AutomationExecutionStatus.SKIPPED_QUIET_HOURS,key,"Janela de silêncio ativa"); metrics.counter("professional.automation.skipped","reason","quiet_hours").increment(); return false; }
  if(!conditionMatches(rule,clientId)) { saveExecution(rule,eventType,referenceId,client,null,AutomationExecutionStatus.SKIPPED_CONDITION,key,"Condição contextual não satisfeita"); metrics.counter("professional.automation.skipped","reason","condition").increment(); return false; }
  var targetPreview=rule.getAssignedToMode()==AutomationAssignedToMode.EVENT_ACTOR?actor:assignee; if(targetPreview==null||targetPreview.isBlank()) targetPreview=assignee; var dayStart=LocalDate.now().atStartOfDay(); if(rule.getMaxExecutionsPerClientDay()>0 && executions.countByRuleIdAndClientIdAndCreatedDateGreaterThanEqual(rule.getId(),clientId,dayStart)>=rule.getMaxExecutionsPerClientDay()){ saveExecution(rule,eventType,referenceId,client,targetPreview,AutomationExecutionStatus.SKIPPED_CONDITION,key,"Limite diário por aluno atingido"); metrics.counter("professional.automation.skipped","reason","client_limit").increment(); return false; } if(targetPreview!=null&&!targetPreview.isBlank()&&rule.getMaxExecutionsPerAssigneeDay()>0&&executions.countByAssignedToAndCreatedDateGreaterThanEqual(targetPreview,dayStart)>=rule.getMaxExecutionsPerAssigneeDay()){ saveExecution(rule,eventType,referenceId,client,targetPreview,AutomationExecutionStatus.SKIPPED_CONDITION,key,"Limite diário por profissional atingido"); metrics.counter("professional.automation.skipped","reason","assignee_limit").increment(); return false; }
  if(rule.getCooldownMinutes()>0){
   var since=LocalDateTime.now().minusMinutes(rule.getCooldownMinutes());
   if(!executions.findRecentForClient(rule.getId(),clientId,since,PageRequest.of(0,1)).isEmpty()){
    saveExecution(rule,eventType,referenceId,client,targetPreview,AutomationExecutionStatus.SKIPPED_COOLDOWN,key,null); metrics.counter("professional.automation.skipped","reason","cooldown").increment(); return false;
   }
  }
  try{
   var target=rule.getAssignedToMode()==AutomationAssignedToMode.EVENT_ACTOR?actor:assignee;
   if(target==null||target.isBlank()) target=assignee;
   if(rule.getActionType()==AutomationActionType.CREATE_NOTIFICATION){
    notifications.create(target,clientId,"AUTOMATION:"+eventType,
      rule.getActionTitle()==null?rule.getName():rule.getActionTitle(),
      rule.getActionMessage()==null?rule.getDescription():rule.getActionMessage(),referenceId,key);
   } else {
    if(target==null||target.isBlank()) throw new IllegalStateException("Automação sem profissional destinatário");
    var due=rule.getActionDueMinutes()==null?null:LocalDateTime.now().plusMinutes(Math.max(0,rule.getActionDueMinutes()));
    followUps.create(clientId,new ProfessionalFollowUpService.CreateFollowUpRequest(
      rule.getActionTitle()==null?rule.getName():rule.getActionTitle(),
      rule.getActionMessage(),rule.getActionPriority()==null?FollowUpPriority.MEDIUM:rule.getActionPriority(),
      due,target,"AUTOMATION",referenceId,key));
   }
   saveExecution(rule,eventType,referenceId,client,target,AutomationExecutionStatus.EXECUTED,key,null); metrics.counter("professional.automation.executed","action",rule.getActionType().name()).increment(); return true;
  }catch(Exception ex){
   saveExecution(rule,eventType,referenceId,client,targetPreview,AutomationExecutionStatus.FAILED,key,ex.getMessage()); metrics.counter("professional.automation.failed").increment(); return false;
  }
 }
 private void saveExecution(ProfessionalAutomationRule rule,String eventType,String referenceId,com.dev.quikkkk.modules.user.entity.ClientProfile client,String assignedTo,AutomationExecutionStatus status,String key,String failure){
  var e=new ProfessionalAutomationExecution();e.setRule(rule);e.setEventType(eventType);e.setEventReferenceId(referenceId);e.setAssignedTo(assignedTo);e.setClient(client);e.setStatus(status);e.setIdempotencyKey(key);e.setExecutedDate(status==AutomationExecutionStatus.EXECUTED?LocalDateTime.now():null);e.setFailureMessage(failure);
  try{executions.saveAndFlush(e);}catch(DataIntegrityViolationException ignored){}
 }
 @Transactional(readOnly=true) public Page<ProfessionalAutomationExecution> history(String clientId,int page,int size){return executions.findByClientIdOrderByCreatedDateDesc(clientId,PageRequest.of(Math.max(0,page),Math.min(100,Math.max(1,size))));}
 @Transactional(readOnly=true) public List<ProfessionalAutomationRule> rules(){return rules.findAll(Sort.by(Sort.Direction.ASC,"createdDate"));}
 @Transactional public ProfessionalAutomationRule setActive(String id,boolean active){var r=rules.findById(id).orElseThrow(()->new IllegalArgumentException("Regra não encontrada"));var old=r.isActive();if(old==active)return r;r.setActive(active);r.setRevision(r.getRevision()+1);var saved=rules.saveAndFlush(r);var a=new ProfessionalAutomationRuleAudit();a.setRule(saved);a.setAction(active?"ACTIVATED":"DEACTIVATED");a.setFromActive(old);a.setToActive(active);a.setRevision(saved.getRevision());a.setDetail(active?"Regra ativada":"Regra desativada");ruleAudit.save(a);metrics.counter("professional.automation.rule_changes","action",active?"activated":"deactivated").increment();return saved;}
 @Transactional(readOnly=true) public AutomationAnalytics analytics(int days){int safe=Math.max(1,Math.min(days,90));var since=LocalDateTime.now().minusDays(safe);long total=executions.countByCreatedDateGreaterThanEqual(since);long executed=executions.countByStatusAndCreatedDateGreaterThanEqual(AutomationExecutionStatus.EXECUTED,since);long failed=executions.countByStatusAndCreatedDateGreaterThanEqual(AutomationExecutionStatus.FAILED,since);long cooldown=executions.countByStatusAndCreatedDateGreaterThanEqual(AutomationExecutionStatus.SKIPPED_COOLDOWN,since);long condition=executions.countByStatusAndCreatedDateGreaterThanEqual(AutomationExecutionStatus.SKIPPED_CONDITION,since);long quiet=executions.countByStatusAndCreatedDateGreaterThanEqual(AutomationExecutionStatus.SKIPPED_QUIET_HOURS,since);return new AutomationAnalytics(safe,total,executed,failed,cooldown,condition,quiet,total==0?0:Math.round(executed*10000d/total)/100d);}
 @Transactional(readOnly=true) public List<ProfessionalAutomationRuleAudit> audit(String id){if(!rules.existsById(id))throw new IllegalArgumentException("Regra não encontrada");return ruleAudit.findByRuleIdOrderByCreatedDateDesc(id);}
 @Transactional public ProfessionalAutomationRule saveRule(RuleRequest request){
  if(request.name()==null||request.name().isBlank()) throw new IllegalArgumentException("Nome da automação é obrigatório");
  try{ProfessionalAutomationEventType.valueOf(request.triggerEvent());}catch(Exception ex){throw new IllegalArgumentException("Evento de automação inválido");}
  if(request.cooldownMinutes()<0) throw new IllegalArgumentException("Cooldown inválido");
  if(request.conditionSeverity()!=null && !Set.of("LOW","MEDIUM","HIGH").contains(request.conditionSeverity())) throw new IllegalArgumentException("Severidade da condição inválida");
  if(!ProfessionalAutomationCondition.known(request.conditionCode())) throw new IllegalArgumentException("Condição contextual inválida");
  var r=new ProfessionalAutomationRule();r.setName(request.name());r.setDescription(request.description());r.setTriggerEvent(request.triggerEvent());r.setActionType(request.actionType());r.setActive(request.active());r.setCooldownMinutes(Math.max(0,request.cooldownMinutes()));r.setActionTitle(request.actionTitle());r.setActionMessage(request.actionMessage());r.setActionPriority(request.actionPriority());r.setActionDueMinutes(request.actionDueMinutes());r.setAssignedToMode(request.assignedToMode()==null?AutomationAssignedToMode.EVENT_ASSIGNEE:request.assignedToMode()); r.setConditionCode(request.conditionCode()); r.setConditionSeverity(request.conditionSeverity()); r.setQuietHoursStart(request.quietHoursStart()); r.setQuietHoursEnd(request.quietHoursEnd()); r.setRevision(1); r.setMaxExecutionsPerClientDay(request.maxExecutionsPerClientDay()<=0?20:Math.min(1000,request.maxExecutionsPerClientDay())); r.setMaxExecutionsPerAssigneeDay(request.maxExecutionsPerAssigneeDay()<=0?100:Math.min(10000,request.maxExecutionsPerAssigneeDay())); var saved=rules.save(r); var auditEntry=new ProfessionalAutomationRuleAudit(); auditEntry.setRule(saved); auditEntry.setAction("CREATED"); auditEntry.setRevision(saved.getRevision()); auditEntry.setToActive(saved.isActive()); auditEntry.setDetail("Regra criada"); ruleAudit.save(auditEntry); metrics.counter("professional.automation.rule_changes","action","created").increment(); return saved;
 }
 private boolean conditionMatches(ProfessionalAutomationRule rule,String clientId){ if(rule.getConditionCode()==null||rule.getConditionCode().isBlank()) return true; var summary=attentionService.getSummary(clientId); return summary.items().stream().anyMatch(i -> rule.getConditionCode().equals(i.code()) && (rule.getConditionSeverity()==null || severity(i.severity())>=severity(rule.getConditionSeverity()))); }
 private int severity(String s){ return switch(s){case "HIGH"->3;case "MEDIUM"->2;default->1;}; }
 private boolean inQuietHours(ProfessionalAutomationRule rule){ var start=rule.getQuietHoursStart(); var end=rule.getQuietHoursEnd(); if(start==null||end==null||start.equals(end)) return false; var now=LocalTime.now(); return start.isBefore(end) ? !now.isBefore(start)&&now.isBefore(end) : !now.isBefore(start)||now.isBefore(end); }
 @Transactional(readOnly=true) public RulePreview preview(String clientId, RuleRequest request){ var matched=conditionMatches(request.conditionCode(),request.conditionSeverity(),clientId); var quiet=inQuietHours(request.quietHoursStart(),request.quietHoursEnd()); return new RulePreview(clientId,matched,!quiet,matched&& !quiet, matched?"Condição satisfeita":"Condição não satisfeita",quiet?"Janela de silêncio ativa":"Fora da janela de silêncio"); }
 private boolean conditionMatches(String code,String severity,String clientId){ if(code==null||code.isBlank()) return true; var s=attentionService.getSummary(clientId); return s.items().stream().anyMatch(i->code.equals(i.code())&&(severity==null||severity(i.severity())>=severity(severity))); }
 private boolean inQuietHours(java.time.LocalTime start,java.time.LocalTime end){if(start==null||end==null||start.equals(end))return false;var now=java.time.LocalTime.now();return start.isBefore(end)?!now.isBefore(start)&&now.isBefore(end):!now.isBefore(start)||now.isBefore(end);}
 public record RuleRequest(String name,String description,String triggerEvent,AutomationActionType actionType,boolean active,int cooldownMinutes,String actionTitle,String actionMessage,FollowUpPriority actionPriority,Integer actionDueMinutes,AutomationAssignedToMode assignedToMode,String conditionCode,String conditionSeverity,java.time.LocalTime quietHoursStart,java.time.LocalTime quietHoursEnd,int maxExecutionsPerClientDay,int maxExecutionsPerAssigneeDay){}
 public record RulePreview(String clientId,boolean conditionMatched,boolean outsideQuietHours,boolean wouldExecute,String conditionDecision,String quietHoursDecision){}
 public record AutomationAnalytics(int days,long total,long executed,long failed,long skippedCooldown,long skippedCondition,long skippedQuietHours,double executionRate){}
}