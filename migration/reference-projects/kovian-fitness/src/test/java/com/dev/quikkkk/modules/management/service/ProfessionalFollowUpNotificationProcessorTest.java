package com.dev.quikkkk.modules.management.service;

import com.dev.quikkkk.modules.management.entity.*;
import com.dev.quikkkk.modules.management.repository.IProfessionalFollowUpRepository;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

class ProfessionalFollowUpNotificationProcessorTest {
 @Test void processesOnlyAssignedDueFollowUpsNotNotifiedToday(){
  var repo=mock(IProfessionalFollowUpRepository.class);
  var notifications=mock(ProfessionalNotificationService.class); var metrics=new SimpleMeterRegistry();
  var f=mock(ProfessionalFollowUp.class);
  when(repo.findDueForNotification(any(),any(),any(PageRequest.class))).thenReturn(List.of(f));
  when(f.getAssignedTo()).thenReturn("trainer"); when(f.getClient()).thenReturn(mock(com.dev.quikkkk.modules.user.entity.ClientProfile.class));
  when(f.getClient().getId()).thenReturn("client"); when(f.getTitle()).thenReturn("Acompanhar");
  var result=new ProfessionalFollowUpNotificationProcessor(repo,notifications,metrics).processDue(10);
  assertThat(result).isEqualTo(1); verify(f).setLastDueNotificationDate(LocalDate.now()); verify(notifications).create(eq("trainer"),eq("client"),eq("FOLLOW_UP_DUE"),eq("Follow-up pendente"),eq("Acompanhar"),any(),contains("follow-up-due:"));
 }
}
