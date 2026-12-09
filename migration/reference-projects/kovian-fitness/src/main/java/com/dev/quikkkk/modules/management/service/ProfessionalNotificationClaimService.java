package com.dev.quikkkk.modules.management.service;
import com.dev.quikkkk.modules.management.repository.IProfessionalNotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service @RequiredArgsConstructor
public class ProfessionalNotificationClaimService {
 private final IProfessionalNotificationRepository repository;
 @Transactional
 public boolean markRead(String userId,String id){
  var n=repository.findByIdForUpdate(id).orElse(null);
  if(n==null||!userId.equals(n.getRecipientUserId())||n.getReadAt()!=null)return false;
  n.setReadAt(java.time.LocalDateTime.now()); return true;
 }
}
