package com.dev.quikkkk.modules.management.service;
import com.dev.quikkkk.modules.management.entity.*;
import com.dev.quikkkk.modules.management.repository.*;
import com.dev.quikkkk.modules.user.repository.IClientProfileRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
class ProfessionalAutomationGovernanceTest {
 @Test void activationCreatesAuditAndIncrementsRevision(){
  var rules=mock(IProfessionalAutomationRuleRepository.class);var executions=mock(IProfessionalAutomationExecutionRepository.class);var clients=mock(IClientProfileRepository.class);var notifications=mock(ProfessionalNotificationService.class);var followUps=mock(ProfessionalFollowUpService.class);var attention=mock(Student360AttentionService.class);var audit=mock(IProfessionalAutomationRuleAuditRepository.class);
  var rule=new ProfessionalAutomationRule();rule.setId("r");rule.setActive(false);rule.setRevision(2);when(rules.findById("r")).thenReturn(java.util.Optional.of(rule));when(rules.saveAndFlush(rule)).thenReturn(rule);when(rules.existsById("r")).thenReturn(true);
  var service=new ProfessionalAutomationService(rules,executions,clients,notifications,followUps,new SimpleMeterRegistry(),attention,audit);
  assertThat(service.setActive("r",true).isActive()).isTrue();assertThat(rule.getRevision()).isEqualTo(3);verify(audit).save(any(ProfessionalAutomationRuleAudit.class));
 }
}