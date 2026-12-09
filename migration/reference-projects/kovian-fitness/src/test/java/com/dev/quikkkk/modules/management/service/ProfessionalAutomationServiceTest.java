package com.dev.quikkkk.modules.management.service;
import com.dev.quikkkk.modules.management.entity.*;
import com.dev.quikkkk.modules.management.repository.*;
import com.dev.quikkkk.modules.user.repository.IClientProfileRepository;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.assertThat;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
class ProfessionalAutomationServiceTest {
 @Test void ignoresDuplicateEvent(){
  var rules=mock(IProfessionalAutomationRuleRepository.class); var executions=mock(IProfessionalAutomationExecutionRepository.class);
  var clients=mock(IClientProfileRepository.class); var notifications=mock(ProfessionalNotificationService.class); var followUps=mock(ProfessionalFollowUpService.class); var attention=mock(Student360AttentionService.class); var ruleAudit=mock(IProfessionalAutomationRuleAuditRepository.class);
  var rule=mock(ProfessionalAutomationRule.class); when(rule.getId()).thenReturn("r"); when(rule.getTriggerEvent()).thenReturn("FOLLOW_UP_CREATED"); when(rules.findByTriggerEventAndActiveTrueOrderByCreatedDateAsc("FOLLOW_UP_CREATED")).thenReturn(java.util.List.of(rule));
  var existing=mock(ProfessionalAutomationExecution.class); when(executions.findByIdempotencyKey("automation:r:FOLLOW_UP_CREATED:f")).thenReturn(java.util.Optional.of(existing));
  assertThat(new ProfessionalAutomationService(rules,executions,clients,notifications,followUps,new SimpleMeterRegistry(),attention,ruleAudit).publish("FOLLOW_UP_CREATED","f","c","t","t")).isZero();
  verifyNoInteractions(notifications,followUps);
 }
 @Test void skipsWhenCooldownHasRecentExecution(){
  var rules=mock(IProfessionalAutomationRuleRepository.class); var executions=mock(IProfessionalAutomationExecutionRepository.class);
  var clients=mock(IClientProfileRepository.class); var notifications=mock(ProfessionalNotificationService.class); var followUps=mock(ProfessionalFollowUpService.class);
  var rule=mock(ProfessionalAutomationRule.class); var client=mock(com.dev.quikkkk.modules.user.entity.ClientProfile.class);
  when(rule.getId()).thenReturn("r"); when(rule.getTriggerEvent()).thenReturn("FOLLOW_UP_CREATED"); when(rule.getCooldownMinutes()).thenReturn(60); when(rule.getActionType()).thenReturn(AutomationActionType.CREATE_NOTIFICATION); when(rule.getAssignedToMode()).thenReturn(AutomationAssignedToMode.EVENT_ASSIGNEE);
  when(rules.findByTriggerEventAndActiveTrueOrderByCreatedDateAsc("FOLLOW_UP_CREATED")).thenReturn(java.util.List.of(rule)); when(executions.findByIdempotencyKey(anyString())).thenReturn(java.util.Optional.empty()); when(clients.findById("c")).thenReturn(java.util.Optional.of(client)); when(executions.findRecentForClient(eq("r"),eq("c"),any(),any())).thenReturn(java.util.List.of(mock(ProfessionalAutomationExecution.class)));
  var result=new ProfessionalAutomationService(rules,executions,clients,notifications,followUps,new SimpleMeterRegistry()).publish("FOLLOW_UP_CREATED","f","c","t","t");
  assertThat(result).isZero(); verifyNoInteractions(notifications,followUps);
 }
}