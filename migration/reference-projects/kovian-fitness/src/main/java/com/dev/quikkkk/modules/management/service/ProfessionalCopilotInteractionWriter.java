package com.dev.quikkkk.modules.management.service;
import com.dev.quikkkk.modules.management.entity.ProfessionalCopilotInteraction;
import com.dev.quikkkk.modules.management.repository.IProfessionalCopilotInteractionRepository;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service @RequiredArgsConstructor
public class ProfessionalCopilotInteractionWriter {
 private final IProfessionalCopilotInteractionRepository repository;
 @Transactional
 public ProfessionalCopilotInteraction save(ClientProfile client,String requestedBy,String question,String response,String mode,String snapshot){
  var entity=new ProfessionalCopilotInteraction();
  entity.setClient(client); entity.setRequestedBy(requestedBy); entity.setQuestion(question); entity.setResponse(response); entity.setMode(mode); entity.setContextSnapshot(snapshot);
  return repository.save(entity);
 }
}
