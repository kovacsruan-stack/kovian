package com.dev.quikkkk.modules.management.service;

import com.dev.quikkkk.modules.management.repository.IProfessionalFollowUpRepository;
import com.dev.quikkkk.modules.user.repository.IClientProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.dev.quikkkk.core.exception.BusinessException;
import static com.dev.quikkkk.core.enums.ErrorCode.CLIENT_PROFILE_NOT_FOUND;

@Service @RequiredArgsConstructor
public class Student360ProfessionalContextService {
 private final IClientProfileRepository clientRepository;
 private final Student360EvolutionService evolutionService;
 private final Student360AttentionService attentionService;
 private final IProfessionalFollowUpRepository followUpRepository;

 @Transactional(readOnly=true)
 public ProfessionalContext getContext(String clientId){
  var client=clientRepository.findWithUserById(clientId).orElseThrow(()->new BusinessException(CLIENT_PROFILE_NOT_FOUND));
  var evolution=evolutionService.getSummary(clientId,180);
  var attention=attentionService.getSummary(clientId);
  var followUps=followUpRepository.findByClientId(clientId,PageRequest.of(0,20)).getContent().stream().map(f ->
    new FollowUpContext(f.getId(),f.getTitle(),f.getStatus().name(),f.getPriority().name(),f.getDueDate(),f.getSourceCode())).toList();
  return new ProfessionalContext(clientId,client.getFirstname()+" "+client.getLastname(),evolution,attention,followUps,
    "Este contexto é informativo e operacional. Não representa diagnóstico clínico e não executa alterações.");
 }
 public record ProfessionalContext(String clientId,String clientName,Student360EvolutionService.EvolutionSummary evolution,
   Student360AttentionService.AttentionSummary attention,java.util.List<FollowUpContext> followUps,String governanceNote){}
 public record FollowUpContext(String id,String title,String status,String priority,java.time.LocalDateTime dueDate,String sourceCode){}
}
