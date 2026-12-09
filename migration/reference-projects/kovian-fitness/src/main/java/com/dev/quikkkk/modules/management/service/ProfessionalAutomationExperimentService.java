package com.dev.quikkkk.modules.management.service;
import com.dev.quikkkk.modules.management.entity.*;
import com.dev.quikkkk.modules.management.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.*;
@Service @RequiredArgsConstructor
public class ProfessionalAutomationExperimentService {
 private final IProfessionalAutomationRuleRepository rules;
 private final IProfessionalAutomationRuleVersionRepository versions;
 private final IProfessionalAutomationRuleExperimentRepository experiments;
 @Transactional public ProfessionalAutomationRuleExperiment create(String ruleId,int versionNumber,String name,String mode,int allocationPercent,String safetyGate,String successMetric){
  var rule=rules.findById(ruleId).orElseThrow(()->new IllegalArgumentException("Regra não encontrada"));
  var version=versions.findByRuleIdAndVersionNumber(ruleId,versionNumber).orElseThrow(()->new IllegalArgumentException("Versão não encontrada"));
  if(!Set.of("SHADOW","AB").contains(mode))throw new IllegalArgumentException("Modo de experimento inválido");
  if(allocationPercent<0||allocationPercent>100)throw new IllegalArgumentException("Alocação deve estar entre 0 e 100");
  if("AB".equals(mode)&&allocationPercent==0)throw new IllegalArgumentException("Experimento AB exige alocação maior que zero");
  if(!"SHADOW".equals(mode)&&!"APPROVED".equals(version.getStatus())&&!"ACTIVE".equals(version.getStatus()))throw new IllegalStateException("A versão precisa estar aprovada para experimento");
  var e=new ProfessionalAutomationRuleExperiment();e.setRule(rule);e.setVersion(version);e.setName(name);e.setMode(mode);e.setStatus("DRAFT");e.setAllocationPercent(allocationPercent);e.setSafetyGate(safetyGate);e.setSuccessMetric(successMetric);return experiments.save(e);
 }
 @Transactional public ProfessionalAutomationRuleExperiment activate(String id){var e=get(id);if(!"DRAFT".equals(e.getStatus()))throw new IllegalStateException("Somente DRAFT pode ser ativado");e.setStatus("ACTIVE");e.setStartDate(LocalDateTime.now());return experiments.save(e);}
 @Transactional public ProfessionalAutomationRuleExperiment pause(String id){var e=get(id);if(!"ACTIVE".equals(e.getStatus()))throw new IllegalStateException("Somente ACTIVE pode ser pausado");e.setStatus("PAUSED");e.setEndDate(LocalDateTime.now());return experiments.save(e);}
 @Transactional public ProfessionalAutomationRuleExperiment complete(String id,String results){var e=get(id);if(!Set.of("ACTIVE","PAUSED").contains(e.getStatus()))throw new IllegalStateException("Experimento não está em execução");e.setStatus("COMPLETED");e.setEndDate(LocalDateTime.now());e.setResultsSummary(results);return experiments.save(e);}
 @Transactional(readOnly=true) public List<ProfessionalAutomationRuleExperiment> list(String ruleId){if(!rules.existsById(ruleId))throw new IllegalArgumentException("Regra não encontrada");return experiments.findByRuleIdOrderByCreatedDateDesc(ruleId);}
 private ProfessionalAutomationRuleExperiment get(String id){return experiments.findById(id).orElseThrow(()->new IllegalArgumentException("Experimento não encontrado"));}
}