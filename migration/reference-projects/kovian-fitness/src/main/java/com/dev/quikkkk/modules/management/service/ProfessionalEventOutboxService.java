package com.dev.quikkkk.modules.management.service;
import com.dev.quikkkk.modules.management.entity.*;
import com.dev.quikkkk.modules.management.repository.*;
import com.dev.quikkkk.modules.user.repository.IClientProfileRepository;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
@Service @RequiredArgsConstructor
public class ProfessionalEventOutboxService {
 private static final int DEFAULT_MAX_ATTEMPTS = 5;
 private final IProfessionalEventOutboxRepository repository; private final IClientProfileRepository clients; private final IProfessionalEventOutboxAuditRepository audit; private final MeterRegistry metrics;
 @Transactional public void enqueue(ProfessionalDomainEvent event){
  String key="event:"+event.type()+":"+event.referenceId();
  if(repository.findByIdempotencyKey(key).isPresent()) return;
  var item=new ProfessionalEventOutbox(); item.setEventType(event.type()); item.setReferenceId(event.referenceId()); item.setAssignee(event.assignee()); item.setActor(event.actor()); item.setSourceCode(event.sourceCode()); item.setCorrelationId(event.correlationId()); item.setStatus(ProfessionalEventOutboxStatus.PENDING); item.setAttempts(0); item.setAvailableAt(LocalDateTime.now()); item.setIdempotencyKey(key);
  if(event.clientId()!=null) clients.findById(event.clientId()).ifPresent(item::setClient);
  try{repository.saveAndFlush(item); recordAudit(item,null,ProfessionalEventOutboxStatus.PENDING,"ENQUEUED","Evento colocado na outbox",null);metrics.counter("professional.outbox.enqueued","event",event.type()).increment();}catch(DataIntegrityViolationException ignored){}
 }
 @Transactional public Optional<ProfessionalEventOutbox> claim(String workerId){
  var list=repository.claimable(LocalDateTime.now(),PageRequest.of(0,1)); if(list.isEmpty()) return Optional.empty();
  var item=list.get(0); var from=item.getStatus(); item.setStatus(ProfessionalEventOutboxStatus.PROCESSING); item.setLockedAt(LocalDateTime.now()); item.setWorkerId(workerId); item.setAttempts(item.getAttempts()+1); recordAudit(item,from,ProfessionalEventOutboxStatus.PROCESSING,"CLAIMED","Evento reivindicado pelo worker",workerId); return Optional.of(item);
 }
 @Transactional public void markProcessed(String id,String workerId){
  var item=repository.findById(id).orElseThrow(); if(!Objects.equals(workerId,item.getWorkerId())) throw new IllegalStateException("Worker não possui claim");
  var from=item.getStatus(); item.setStatus(ProfessionalEventOutboxStatus.PROCESSED); item.setProcessedAt(LocalDateTime.now()); item.setLockedAt(null); item.setLastError(null); recordAudit(item,from,ProfessionalEventOutboxStatus.PROCESSED,"PROCESSED","Evento processado com sucesso",workerId);
 }
 @Transactional public void markFailure(String id,String workerId,Exception error,int maxAttempts){
  var item=repository.findById(id).orElseThrow(); if(!Objects.equals(workerId,item.getWorkerId())) throw new IllegalStateException("Worker não possui claim");
  var from=item.getStatus(); item.setLastError(trim(error.getMessage())); item.setLockedAt(null);
  if(item.getAttempts()>=maxAttempts){item.setStatus(ProfessionalEventOutboxStatus.DEAD_LETTER); recordAudit(item,from,ProfessionalEventOutboxStatus.DEAD_LETTER,"DEAD_LETTER",trim(error.getMessage()),workerId); metrics.counter("professional.outbox.dead_letter").increment();}
  else {item.setStatus(ProfessionalEventOutboxStatus.FAILED);item.setAvailableAt(LocalDateTime.now().plusSeconds(backoffSeconds(item.getAttempts()))); recordAudit(item,from,ProfessionalEventOutboxStatus.FAILED,"FAILED",trim(error.getMessage()),workerId);}
  metrics.counter("professional.outbox.failed").increment();
 }
 @Transactional public int recoverStale(Duration age){
  var stale=repository.staleProcessing(LocalDateTime.now().minus(age),PageRequest.of(0,200)); int recovered=0;
  for(var item:stale){var from=item.getStatus();var to=item.getAttempts()>=DEFAULT_MAX_ATTEMPTS?ProfessionalEventOutboxStatus.DEAD_LETTER:ProfessionalEventOutboxStatus.FAILED;item.setStatus(to);item.setLockedAt(null);item.setWorkerId(null);item.setAvailableAt(LocalDateTime.now());recordAudit(item,from,to,"RECOVERED","Worker lock expirado",null);recovered++;}
  return recovered;
 }
 @Transactional public boolean reprocess(String id){
  var item=repository.findById(id).orElseThrow(); if(item.getStatus()!=ProfessionalEventOutboxStatus.DEAD_LETTER && item.getStatus()!=ProfessionalEventOutboxStatus.FAILED) return false;
  var from=item.getStatus(); item.setStatus(ProfessionalEventOutboxStatus.PENDING);item.setAvailableAt(LocalDateTime.now());item.setLockedAt(null);item.setWorkerId(null);item.setLastError(null);recordAudit(item,from,ProfessionalEventOutboxStatus.PENDING,"REPROCESSED","Reprocessamento manual solicitado",null);return true;
 }
 private long backoffSeconds(int attempts){long base=Math.min(900,30L*(1L << Math.min(5,Math.max(0,attempts-1))));return base+ThreadLocalRandom.current().nextLong(0,Math.max(1,base/4));}
 private String trim(String s){if(s==null)return "Erro desconhecido";return s.length()>2000?s.substring(0,2000):s;}
 @Transactional public int purgeProcessed(Duration retention){var cutoff=LocalDateTime.now().minus(retention); audit.deleteForProcessedBefore(cutoff); return repository.deleteProcessedBefore(cutoff);}
 @Transactional(readOnly=true) public long readyCount(){return repository.countReady(LocalDateTime.now());}
 @Transactional(readOnly=true) public org.springframework.data.domain.Page<ProfessionalEventOutboxAudit> audit(String id,int page,int size){return audit.findByOutboxIdOrderByCreatedDateDesc(id,PageRequest.of(Math.max(0,page),Math.min(100,Math.max(1,size))));}
 private void recordAudit(ProfessionalEventOutbox item,ProfessionalEventOutboxStatus from,ProfessionalEventOutboxStatus to,String action,String detail,String actor){var a=new ProfessionalEventOutboxAudit();a.setOutbox(item);a.setAction(action);a.setFromStatus(from==null?null:from.name());a.setToStatus(to==null?null:to.name());a.setDetail(detail);a.setActor(actor);audit.save(a);}
 @Transactional(readOnly=true) public long count(ProfessionalEventOutboxStatus status){return repository.countByStatus(status);}
 @Transactional(readOnly=true) public org.springframework.data.domain.Page<ProfessionalEventOutbox> list(ProfessionalEventOutboxStatus status,int page,int size){return repository.findByStatusOrderByCreatedDateAsc(status,PageRequest.of(Math.max(0,page),Math.min(100,Math.max(1,size))));}
}