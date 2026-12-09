package com.dev.quikkkk.modules.management.service;
import com.dev.quikkkk.modules.management.entity.*;
import com.dev.quikkkk.modules.management.repository.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.*;
@Service @RequiredArgsConstructor
public class ProfessionalAutomationRuleVersionService {
 private final IProfessionalAutomationRuleRepository rules;
 private final IProfessionalAutomationRuleVersionRepository versions;
 private final IProfessionalAutomationRuleAuditRepository audits;
 private final ObjectMapper mapper;

 @Transactional
 public ProfessionalAutomationRuleVersion createDraft(String ruleId,String changeNote){
  var rule=rules.findById(ruleId).orElseThrow(()->new IllegalArgumentException("Regra não encontrada"));
  int next=versions.findTopByRuleIdOrderByVersionNumberDesc(ruleId).map(v->v.getVersionNumber()+1).orElse(1);
  try{
   var v=new ProfessionalAutomationRuleVersion();v.setRule(rule);v.setVersionNumber(next);v.setStatus("DRAFT");v.setSnapshotJson(mapper.writeValueAsString(snapshot(rule)));v.setChangeNote(changeNote);return versions.save(v);
  }catch(Exception e){throw new IllegalStateException("Não foi possível criar a versão da regra",e);}
 }
 @Transactional(readOnly=true) public List<ProfessionalAutomationRuleVersion> list(String ruleId){if(!rules.existsById(ruleId))throw new IllegalArgumentException("Regra não encontrada");return versions.findByRuleIdOrderByVersionNumberDesc(ruleId);}
 @Transactional
 public ProfessionalAutomationRuleVersion approve(String versionId){
  var v=versions.findById(versionId).orElseThrow(()->new IllegalArgumentException("Versão não encontrada"));
  if(!"DRAFT".equals(v.getStatus()))throw new IllegalStateException("Somente versões DRAFT podem ser aprovadas");
  v.setStatus("APPROVED");v.setApprovedDate(LocalDateTime.now());v.setApprovedBy("ADMIN");
  return versions.save(v);
 }
 @Transactional
 public ProfessionalAutomationRuleVersion publish(String versionId){
  var v=versions.findById(versionId).orElseThrow(()->new IllegalArgumentException("Versão não encontrada"));
  if(!"APPROVED".equals(v.getStatus()))throw new IllegalStateException("Somente versões APPROVED podem ser publicadas");
  var rule=v.getRule();apply(rule,v.getSnapshotJson());rule.setRevision(Math.max(rule.getRevision()+1,v.getVersionNumber()));var saved=rules.saveAndFlush(rule);
  v.setStatus("ACTIVE");v.setPublishedDate(LocalDateTime.now());v.setPublishedBy("ADMIN");versions.save(v);
  var audit=new ProfessionalAutomationRuleAudit();audit.setRule(saved);audit.setAction("VERSION_PUBLISHED");audit.setRevision(saved.getRevision());audit.setToActive(saved.isActive());audit.setDetail("Versão "+v.getVersionNumber()+" publicada");audits.save(audit);
  return v;
 }
 @Transactional
 public ProfessionalAutomationRuleVersion rollback(String ruleId,int versionNumber){
  var target=versions.findByRuleIdAndVersionNumber(ruleId,versionNumber).orElseThrow(()->new IllegalArgumentException("Versão não encontrada"));
  if(!Set.of("ACTIVE","APPROVED").contains(target.getStatus()))throw new IllegalStateException("Versão não disponível para rollback");
  var rule=target.getRule();apply(rule,target.getSnapshotJson());rule.setRevision(rule.getRevision()+1);var saved=rules.saveAndFlush(rule);
  versions.findByRuleIdOrderByVersionNumberDesc(ruleId).forEach(v->{if("ACTIVE".equals(v.getStatus()))v.setStatus("ROLLED_BACK");});
  target.setStatus("ACTIVE");target.setPublishedDate(LocalDateTime.now());target.setPublishedBy("ADMIN");versions.saveAll(versions.findByRuleIdOrderByVersionNumberDesc(ruleId));
  var audit=new ProfessionalAutomationRuleAudit();audit.setRule(saved);audit.setAction("VERSION_ROLLED_BACK");audit.setRevision(saved.getRevision());audit.setToActive(saved.isActive());audit.setDetail("Rollback para versão "+versionNumber);audits.save(audit);return target;
 }
 private Map<String,Object> snapshot(ProfessionalAutomationRule r){var m=new LinkedHashMap<String,Object>();m.put("name",r.getName());m.put("description",r.getDescription());m.put("triggerEvent",r.getTriggerEvent());m.put("actionType",r.getActionType());m.put("active",r.isActive());m.put("cooldownMinutes",r.getCooldownMinutes());m.put("actionTitle",r.getActionTitle());m.put("actionMessage",r.getActionMessage());m.put("actionPriority",r.getActionPriority());m.put("actionDueMinutes",r.getActionDueMinutes());m.put("assignedToMode",r.getAssignedToMode());m.put("conditionCode",r.getConditionCode());m.put("conditionSeverity",r.getConditionSeverity());m.put("quietHoursStart",r.getQuietHoursStart());m.put("quietHoursEnd",r.getQuietHoursEnd());m.put("maxExecutionsPerClientDay",r.getMaxExecutionsPerClientDay());m.put("maxExecutionsPerAssigneeDay",r.getMaxExecutionsPerAssigneeDay());return m;}
 private void apply(ProfessionalAutomationRule r,String json){try{JsonNode n=mapper.readTree(json);r.setName(text(n,"name"));r.setDescription(text(n,"description"));r.setTriggerEvent(text(n,"triggerEvent"));r.setActionType(AutomationActionType.valueOf(text(n,"actionType")));r.setActive(n.path("active").asBoolean());r.setCooldownMinutes(n.path("cooldownMinutes").asInt());r.setActionTitle(text(n,"actionTitle"));r.setActionMessage(text(n,"actionMessage"));r.setActionPriority(enumValue(FollowUpPriority.class,text(n,"actionPriority")));r.setActionDueMinutes(n.path("actionDueMinutes").isNull()?null:n.path("actionDueMinutes").asInt());r.setAssignedToMode(enumValue(AutomationAssignedToMode.class,text(n,"assignedToMode")));r.setConditionCode(text(n,"conditionCode"));r.setConditionSeverity(text(n,"conditionSeverity"));r.setQuietHoursStart(parseTime(text(n,"quietHoursStart")));r.setQuietHoursEnd(parseTime(text(n,"quietHoursEnd")));r.setMaxExecutionsPerClientDay(n.path("maxExecutionsPerClientDay").asInt(20));r.setMaxExecutionsPerAssigneeDay(n.path("maxExecutionsPerAssigneeDay").asInt(100));}catch(Exception e){throw new IllegalStateException("Snapshot de regra inválido",e);}}
 private String text(JsonNode n,String k){return n.path(k).isNull()?null:n.path(k).asText(null);}
 private <E extends Enum<E>> E enumValue(Class<E> type,String value){return value==null?null:Enum.valueOf(type,value);}
 private java.time.LocalTime parseTime(String value){return value==null?null:java.time.LocalTime.parse(value);}
}