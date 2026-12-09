package com.dev.quikkkk.modules.management.service;
import com.dev.quikkkk.modules.management.entity.*;
import com.dev.quikkkk.modules.management.repository.*;
import com.dev.quikkkk.modules.user.repository.IClientProfileRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProfessionalOperationalIntelligenceServiceTest {
 @Test void generatesHighPriorityRecommendationFromHighAttention(){
  var clients=mock(IClientProfileRepository.class);var attention=mock(Student360AttentionService.class);var performance=mock(Student360PerformanceService.class);var repo=mock(IProfessionalStudentOperationalRecommendationRepository.class);var metrics=new SimpleMeterRegistry();when(performance.getSummary(anyString(),eq(90))).thenReturn(new Student360PerformanceService.PerformanceSummary(90,null,null,4,4,4,4,40,null,null,null,null,null,List.of(),List.of(),"STABLE"));
  var item=new Student360AttentionService.AttentionItem("NO_EXECUTION","Sem execução","Aluno sem execução recente.","HIGH","Fazer contato");
  when(clients.findWithUserById("c")).thenReturn(Optional.of(mock(com.dev.quikkkk.modules.user.entity.ClientProfile.class)));
  when(attention.getSummary("c")).thenReturn(new Student360AttentionService.AttentionSummary("c",1,List.of(item)));
  when(repo.findFirstByClientIdAndStatusOrderByGeneratedDateDesc("c","OPEN")).thenReturn(Optional.empty());
  when(repo.save(any())).thenAnswer(invocation -> {
   var saved=(ProfessionalStudentOperationalRecommendation) invocation.getArgument(0);
   saved.setId("r");
   return saved;
  });
  var result=new ProfessionalOperationalIntelligenceService(clients,attention,performance,repo,metrics).generate("c");
  assertThat(result.score()).isEqualTo(35);assertThat(result.recommendationId()).isEqualTo("r");assertThat(result.priority()).isEqualTo("MEDIUM");verify(repo).save(any());
 }
 @Test void feedbackRequiresValidDecision(){
  var clients=mock(IClientProfileRepository.class);var attention=mock(Student360AttentionService.class);var performance=mock(Student360PerformanceService.class);var repo=mock(IProfessionalStudentOperationalRecommendationRepository.class);var r=new ProfessionalStudentOperationalRecommendation();r.setId("r");r.setClientId("c");when(repo.findById("r")).thenReturn(Optional.of(r));when(repo.save(r)).thenReturn(r);
  var service=new ProfessionalOperationalIntelligenceService(clients,attention,performance,repo,new SimpleMeterRegistry());
  assertThatThrownBy(()->service.feedback("r","INVALID",null)).isInstanceOf(IllegalArgumentException.class);
  service.feedbackForClient("c","r","ACCEPTED","Aplicar contato");assertThat(r.getStatus()).isEqualTo("REVIEWED");assertThat(r.getActedAt()).isNotNull();
 }
 @Test void rejectsFeedbackForAnotherClient(){
  var clients=mock(IClientProfileRepository.class);var attention=mock(Student360AttentionService.class);var performance=mock(Student360PerformanceService.class);var repo=mock(IProfessionalStudentOperationalRecommendationRepository.class);var r=new ProfessionalStudentOperationalRecommendation();r.setClientId("owner");when(repo.findById("r")).thenReturn(Optional.of(r));
  var service=new ProfessionalOperationalIntelligenceService(clients,attention,performance,repo,new SimpleMeterRegistry());
  assertThatThrownBy(()->service.feedbackForClient("other","r","ACCEPTED",null)).isInstanceOf(IllegalArgumentException.class);
 }
}