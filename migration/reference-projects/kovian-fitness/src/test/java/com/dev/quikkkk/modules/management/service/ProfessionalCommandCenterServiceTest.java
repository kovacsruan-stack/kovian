package com.dev.quikkkk.modules.management.service;
import com.dev.quikkkk.modules.management.entity.*;
import com.dev.quikkkk.modules.management.repository.IProfessionalFollowUpRepository;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.*;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ProfessionalCommandCenterServiceTest {
 @Test void summaryAggregatesOperationalCounters(){
  var repo=mock(IProfessionalFollowUpRepository.class); var notifications=mock(ProfessionalNotificationService.class);
  when(repo.countOpenByAssignedTo("t")).thenReturn(5L); when(repo.countDueByAssignedTo(eq("t"),any())).thenReturn(2L); when(notifications.unreadCount("t")).thenReturn(3L);
  var result=new ProfessionalCommandCenterService(repo,notifications).getSummary("t");
  assertThat(result.openFollowUps()).isEqualTo(5); assertThat(result.dueFollowUps()).isEqualTo(2); assertThat(result.unreadNotifications()).isEqualTo(3); assertThat(result.totalPending()).isEqualTo(8);
 }
 @Test void filtersAndMapsFollowUps(){
  var repo=mock(IProfessionalFollowUpRepository.class); var notifications=mock(ProfessionalNotificationService.class);
  var f=mock(ProfessionalFollowUp.class); var client=mock(com.dev.quikkkk.modules.user.entity.ClientProfile.class);
  when(repo.findCommandCenter(eq("t"),isNull(),isNull(),eq("aluno"),any(Pageable.class))).thenReturn(new PageImpl<>(List.of(f)));
  when(f.getId()).thenReturn("f"); when(f.getClient()).thenReturn(client); when(client.getId()).thenReturn("c"); when(client.getFirstname()).thenReturn("Ana"); when(client.getLastname()).thenReturn("Silva"); when(f.getTitle()).thenReturn("Retorno"); when(f.getDescription()).thenReturn("Acompanhar"); when(f.getStatus()).thenReturn(FollowUpStatus.OPEN); when(f.getPriority()).thenReturn(FollowUpPriority.HIGH); when(f.getAssignedTo()).thenReturn("t");
  var result=new ProfessionalCommandCenterService(repo,notifications).getFollowUps("t",null,null,"aluno",0,20);
  assertThat(result.getTotalElements()).isEqualTo(1); assertThat(result.getContent().get(0).clientName()).isEqualTo("Ana Silva"); assertThat(result.getContent().get(0).priority()).isEqualTo("HIGH");
 }
}
