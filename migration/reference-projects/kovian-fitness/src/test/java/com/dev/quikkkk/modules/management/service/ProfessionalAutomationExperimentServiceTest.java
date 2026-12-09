package com.dev.quikkkk.modules.management.service;
import com.dev.quikkkk.modules.management.entity.*;
import com.dev.quikkkk.modules.management.repository.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
class ProfessionalAutomationExperimentServiceTest {
 @Test void shadowExperimentStartsAsDraft(){
  var rules=mock(IProfessionalAutomationRuleRepository.class);var versions=mock(IProfessionalAutomationRuleVersionRepository.class);var experiments=mock(IProfessionalAutomationRuleExperimentRepository.class);
  var rule=new ProfessionalAutomationRule();rule.setId("r");var version=new ProfessionalAutomationRuleVersion();version.setId("v");version.setRule(rule);version.setVersionNumber(2);version.setStatus("DRAFT");
  when(rules.findById("r")).thenReturn(Optional.of(rule));when(versions.findByRuleIdAndVersionNumber("r",2)).thenReturn(Optional.of(version));when(experiments.save(any())).thenAnswer(i->i.getArgument(0));
  var service=new ProfessionalAutomationExperimentService(rules,versions,experiments);
  var result=service.create("r",2,"Shadow","SHADOW",0,"Sem mutação","Aceitação");
  assertThat(result.getStatus()).isEqualTo("DRAFT");assertThat(result.getMode()).isEqualTo("SHADOW");
 }
 @Test void abExperimentRequiresApprovedVersionAndAllocation(){
  var rules=mock(IProfessionalAutomationRuleRepository.class);var versions=mock(IProfessionalAutomationRuleVersionRepository.class);var experiments=mock(IProfessionalAutomationRuleExperimentRepository.class);
  var rule=new ProfessionalAutomationRule();rule.setId("r");var version=new ProfessionalAutomationRuleVersion();version.setRule(rule);version.setVersionNumber(1);version.setStatus("DRAFT");
  when(rules.findById("r")).thenReturn(Optional.of(rule));when(versions.findByRuleIdAndVersionNumber("r",1)).thenReturn(Optional.of(version));
  var service=new ProfessionalAutomationExperimentService(rules,versions,experiments);
  assertThatThrownBy(()->service.create("r",1,"AB","AB",0,null,null)).isInstanceOf(IllegalArgumentException.class);
  assertThatThrownBy(()->service.create("r",1,"AB","AB",20,null,null)).isInstanceOf(IllegalStateException.class);
 }
}