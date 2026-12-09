package com.dev.quikkkk.modules.management.service;
import com.dev.quikkkk.modules.management.entity.ProfessionalNotification;
import com.dev.quikkkk.modules.management.repository.IProfessionalNotificationRepository;
import org.junit.jupiter.api.Test;
import java.util.Optional;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
class ProfessionalNotificationClaimServiceTest {
 @Test void marksUnreadNotificationReadForOwner(){
  var repo=mock(IProfessionalNotificationRepository.class); var n=mock(ProfessionalNotification.class);
  when(repo.findByIdForUpdate("1")).thenReturn(Optional.of(n)); when(n.getRecipientUserId()).thenReturn("u"); when(n.getReadAt()).thenReturn(null);
  assertThat(new ProfessionalNotificationClaimService(repo).markRead("u","1")).isTrue(); verify(n).setReadAt(any());
 }
 @Test void rejectsNotificationOwnedByAnotherUser(){
  var repo=mock(IProfessionalNotificationRepository.class); var n=mock(ProfessionalNotification.class);
  when(repo.findByIdForUpdate("1")).thenReturn(Optional.of(n)); when(n.getRecipientUserId()).thenReturn("other");
  assertThat(new ProfessionalNotificationClaimService(repo).markRead("u","1")).isFalse(); verify(n,never()).setReadAt(any());
 }
}
