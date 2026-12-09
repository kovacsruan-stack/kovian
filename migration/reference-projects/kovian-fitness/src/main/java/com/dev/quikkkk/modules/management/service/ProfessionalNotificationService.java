package com.dev.quikkkk.modules.management.service;
import com.dev.quikkkk.modules.management.entity.*;
import com.dev.quikkkk.modules.management.repository.*;
import com.dev.quikkkk.modules.user.repository.IClientProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import io.micrometer.core.instrument.MeterRegistry;

@Service @RequiredArgsConstructor
public class ProfessionalNotificationService {
 private final IProfessionalNotificationRepository repository;
 private final IClientProfileRepository clientRepository;
 private final ProfessionalNotificationClaimService claimService;
 private final MeterRegistry metrics;
 @Transactional
 public NotificationResponse create(String recipientUserId,String clientId,String type,String title,String message,String referenceId,String key){
  var existing=repository.findByIdempotencyKey(key); if(existing.isPresent()) return toResponse(existing.get());
  var n=new ProfessionalNotification(); n.setRecipientUserId(recipientUserId); n.setType(type); n.setTitle(title); n.setMessage(message); n.setReferenceId(referenceId); n.setIdempotencyKey(key);
  if(clientId!=null){ var client=clientRepository.findById(clientId).orElseThrow(() -> new IllegalArgumentException("Aluno não encontrado")); n.setClient(client); }
  try{var response=toResponse(repository.saveAndFlush(n)); metrics.counter("professional.notifications.created","type",type).increment(); return response;}catch(DataIntegrityViolationException race){return repository.findByIdempotencyKey(key).map(this::toResponse).orElseThrow(()->race);}
 }
 @Transactional(readOnly=true) public Page<NotificationResponse> list(String userId,int page,int size){return repository.findByRecipientUserIdOrderByCreatedDateDesc(userId,PageRequest.of(Math.max(0,page),Math.max(1,Math.min(size,100)))).map(this::toResponse);}
 @Transactional(readOnly=true) public long unreadCount(String userId){return repository.countByRecipientUserIdAndReadAtIsNull(userId);}
 @Transactional(readOnly=true) public List<NotificationResponse> since(String userId,LocalDateTime since,int limit){return repository.findSince(userId,since,PageRequest.of(0,Math.max(1,Math.min(limit,100)))).stream().map(this::toResponse).toList();}
 @Transactional(readOnly=true) public List<NotificationResponse> unread(String userId,int limit){return repository.findUnreadByRecipient(userId,PageRequest.of(0,Math.max(1,Math.min(limit,100)))).stream().map(this::toResponse).toList();}
 @Transactional(readOnly=true) public List<NotificationGroup> unreadGroups(String userId,int limit){
  var grouped=new LinkedHashMap<String,List<NotificationResponse>>();
  for(var n:unread(userId,limit)){grouped.computeIfAbsent(n.clientId()==null?"GENERAL":n.clientId(),k->new java.util.ArrayList<>()).add(n);}
  return grouped.entrySet().stream().map(e->new NotificationGroup(e.getKey(),e.getValue().size(),e.getValue())).toList();
 }
 @Transactional public int markAllRead(String userId){int changed=repository.markAllRead(userId,LocalDateTime.now()); metrics.counter("professional.notifications.read_all").increment(); metrics.counter("professional.notifications.read_all.items").increment(changed); return changed;}
 @Transactional(readOnly=true) public NotificationResponse markRead(String userId,String id){
  var n=repository.findById(id).orElseThrow(()->new IllegalArgumentException("Notificação não encontrada"));
  if(!userId.equals(n.getRecipientUserId())) throw new IllegalArgumentException("Notificação não pertence ao usuário");
  claimService.markRead(userId,id); return toResponse(repository.findById(id).orElseThrow());
 }
 private NotificationResponse toResponse(ProfessionalNotification n){String clientId=n.getClient()==null?null:n.getClient().getId(); String actionUrl=clientId==null?null:"/alunos/"+clientId+"/360"; return new NotificationResponse(n.getId(),clientId,n.getType(),n.getTitle(),n.getMessage(),n.getReferenceId(),n.getReadAt(),n.getCreatedDate(),actionUrl);}
 public record NotificationResponse(String id,String clientId,String type,String title,String message,String referenceId,LocalDateTime readAt,LocalDateTime createdDate,String actionUrl){}
 public record NotificationGroup(String clientId,long unreadCount,List<NotificationResponse> notifications){}
}
