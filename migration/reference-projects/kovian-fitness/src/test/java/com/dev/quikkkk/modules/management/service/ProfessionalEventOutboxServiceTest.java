package com.dev.quikkkk.modules.management.service;
import com.dev.quikkkk.modules.management.entity.*;
import com.dev.quikkkk.modules.management.repository.*;
import com.dev.quikkkk.modules.user.repository.IClientProfileRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import java.util.Optional;
class ProfessionalEventOutboxServiceTest {
 @Test void enqueueIsIdempotent(){
  var repo=mock(IProfessionalEventOutboxRepository.class); var clients=mock(IClientProfileRepository.class); var audit=mock(IProfessionalEventOutboxAuditRepository.class); var metrics=new SimpleMeterRegistry();
  when(repo.findByIdempotencyKey("event:X:r")).thenReturn(Optional.of(mock(ProfessionalEventOutbox.class)));
  new ProfessionalEventOutboxService(repo,clients,audit,metrics).enqueue(new ProfessionalDomainEvent("X","r","c","a","u",null));
  verify(repo,never()).saveAndFlush(any());
 }
 @Test void deadLetterAfterMaxAttempts(){
  var repo=mock(IProfessionalEventOutboxRepository.class); var clients=mock(IClientProfileRepository.class); var audit=mock(IProfessionalEventOutboxAuditRepository.class); var metrics=new SimpleMeterRegistry();
  var item=mock(ProfessionalEventOutbox.class); when(item.getId()).thenReturn("1"); when(item.getWorkerId()).thenReturn("w"); when(item.getAttempts()).thenReturn(5); when(repo.findById("1")).thenReturn(Optional.of(item));
  new ProfessionalEventOutboxService(repo,clients,audit,metrics).markFailure("1","w",new RuntimeException("boom"),5);
  verify(item).setStatus(ProfessionalEventOutboxStatus.DEAD_LETTER); assertThat(metrics.counter("professional.outbox.dead_letter").count()).isEqualTo(1);
 }
 @Test void reprocessOnlyFailedOrDeadLetter(){
  var repo=mock(IProfessionalEventOutboxRepository.class); var clients=mock(IClientProfileRepository.class); var audit=mock(IProfessionalEventOutboxAuditRepository.class); var metrics=new SimpleMeterRegistry();
  var item=mock(ProfessionalEventOutbox.class); when(item.getStatus()).thenReturn(ProfessionalEventOutboxStatus.DEAD_LETTER); when(repo.findById("1")).thenReturn(Optional.of(item));
  assertThat(new ProfessionalEventOutboxService(repo,clients,audit,metrics).reprocess("1")).isTrue();
  verify(item).setStatus(ProfessionalEventOutboxStatus.PENDING);
 }
 @Test void staleRecoveryUsesConfiguredMaximumAttempts(){
  var repo=mock(IProfessionalEventOutboxRepository.class); var clients=mock(IClientProfileRepository.class); var audit=mock(IProfessionalEventOutboxAuditRepository.class); var metrics=new SimpleMeterRegistry();
  var item=mock(ProfessionalEventOutbox.class); when(item.getStatus()).thenReturn(ProfessionalEventOutboxStatus.PROCESSING); when(item.getAttempts()).thenReturn(8);
  when(repo.staleProcessing(any(),any())).thenReturn(java.util.List.of(item));
  var service=new ProfessionalEventOutboxService(repo,clients,audit,metrics);
  assertThat(service.recoverStale(java.time.Duration.ofMinutes(10))).isEqualTo(1);
  verify(item).setStatus(ProfessionalEventOutboxStatus.DEAD_LETTER);
 }
}