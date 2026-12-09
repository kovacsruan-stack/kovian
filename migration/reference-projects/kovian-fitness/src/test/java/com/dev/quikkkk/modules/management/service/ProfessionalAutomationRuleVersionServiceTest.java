package com.dev.quikkkk.modules.management.service;
import com.dev.quikkkk.modules.management.entity.*;
import com.dev.quikkkk.modules.management.repository.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
class ProfessionalAutomationRuleVersionServiceTest {
 @Test void createsDraftAndRequiresApprovalBeforePublish(){
  var rules=mock(IProfessionalAutomationRuleRepository.class);var versions=mock(IProfessionalAutomationRuleVersionRepository.class);var audits=mock(IProfessionalAutomationRuleAuditRepository.class);
  var rule=new ProfessionalAutomationRule();rule.setId("r");rule.setName("Contato");rule.setTriggerEvent("FOLLOW_UP_CREATED");rule.setActionType(AutomationActionType.CREATE_NOTIFICATION);rule.setRevision(1);
  when(rules.findById("r")).thenReturn(Optional.of(rule));when(versions.findTopByRuleIdOrderByVersionNumberDesc("r")).thenReturn(Optional.empty());
  var draft=new ProfessionalAutomationRuleVersion();draft.setId("v1");when(versions.save(any())).thenAnswer(i->i.getArgument(0));
  var service=new ProfessionalAutomationRuleVersionService(rules,versions,audits,new ObjectMapper().findAndRegisterModules());
  var created=service.createDraft("r","ajuste");
  assertThat(created.getStatus()).isEqualTo("DRAFT");assertThat(created.getVersionNumber()).isEqualTo(1);
  assertThatThrownBy(()->service.publish("v1")).isInstanceOf(IllegalArgumentException.class);
 }
 @Test void approvedVersionCanBePublished(){
  var rules=mock(IProfessionalAutomationRuleRepository.class);var versions=mock(IProfessionalAutomationRuleVersionRepository.class);var audits=mock(IProfessionalAutomationRuleAuditRepository.class);
  var rule=new ProfessionalAutomationRule();rule.setId("r");rule.setName("Contato");rule.setTriggerEvent("FOLLOW_UP_CREATED");rule.setActionType(AutomationActionType.CREATE_NOTIFICATION);rule.setRevision(1);
  var v=new ProfessionalAutomationRuleVersion();v.setId("v1");v.setRule(rule);v.setVersionNumber(2);v.setStatus("APPROVED");v.setSnapshotJson("{\"name\":\"Contato 2\",\"description\":null,\"triggerEvent\":\"FOLLOW_UP_CREATED\",\"actionType\":\"CREATE_NOTIFICATION\",\"active\":true,\"cooldownMinutes\":10,\"assignedToMode\":\"EVENT_ASSIGNEE\",\"maxExecutionsPerClientDay\":20,\"maxExecutionsPerAssigneeDay\":100}");
  when(versions.findById("v1")).thenReturn(Optional.of(v));when(rules.saveAndFlush(rule)).thenReturn(rule);when(versions.findByRuleIdOrderByVersionNumberDesc("r")).thenReturn(List.of(v));when(versions.save(v)).thenReturn(v);when(versions.saveAll(any())).thenAnswer(i->i.getArgument(0));when(audits.save(any())).thenAnswer(i->i.getArgument(0));
  var service=new ProfessionalAutomationRuleVersionService(rules,versions,audits,new ObjectMapper().findAndRegisterModules());
  var published=service.publish("v1");
  assertThat(published.getStatus()).isEqualTo("ACTIVE");assertThat(rule.getName()).isEqualTo("Contato 2");verify(audits).save(any());
 }
}