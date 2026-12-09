package com.dev.quikkkk.modules.management.service;
import com.dev.quikkkk.modules.management.repository.IProfessionalNotificationRepository;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
class ProfessionalNotificationAnalyticsServiceTest {
 @Test void aggregatesNotificationTypes(){
  var repo=mock(IProfessionalNotificationRepository.class);
  when(repo.countByTypeSince(eq("t"),any())).thenReturn(List.of(new Object[]{"FOLLOW_UP_DUE",3L},new Object[]{"GENERAL",2L}));
  when(repo.countByRecipientUserIdAndReadAtIsNull("t")).thenReturn(1L);
  var a=new ProfessionalNotificationAnalyticsService(repo).get("t",30);
  assertThat(a.total()).isEqualTo(5); assertThat(a.unread()).isEqualTo(1); assertThat(a.byType()).containsEntry("FOLLOW_UP_DUE",3L);
 }
}
