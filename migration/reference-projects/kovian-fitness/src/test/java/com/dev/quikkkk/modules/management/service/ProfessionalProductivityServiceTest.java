package com.dev.quikkkk.modules.management.service;
import com.dev.quikkkk.modules.management.repository.IProfessionalFollowUpRepository;
import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ProfessionalProductivityServiceTest {
 @Test void calculatesSevenDayCompletionRateFromOperationalCounters(){
  var repo=mock(IProfessionalFollowUpRepository.class);
  when(repo.countCompletedSince(eq("trainer"),any())).thenReturn(2L,8L);
  when(repo.countDueBetween(eq("trainer"),any(),any())).thenReturn(3L,10L);
  var result=new ProfessionalProductivityService(repo).get("trainer");
  assertThat(result.completedToday()).isEqualTo(2);
  assertThat(result.completedLast7Days()).isEqualTo(8);
  assertThat(result.dueToday()).isEqualTo(3);
  assertThat(result.dueLast7Days()).isEqualTo(10);
  assertThat(result.completionRate()).isEqualTo(80.0);
 }
}
