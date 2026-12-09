package com.dev.quikkkk.modules.management.service;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.modules.management.repository.IProfessionalCopilotInteractionRepository;
import com.dev.quikkkk.modules.user.repository.IClientProfileRepository;
import com.dev.quikkkk.modules.management.service.copilot.ProfessionalCopilotProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import static com.dev.quikkkk.core.enums.ErrorCode.CLIENT_PROFILE_NOT_FOUND;

@Service @RequiredArgsConstructor
public class ProfessionalCopilotService {
 private final IClientProfileRepository clientRepository;
 private final Student360ProfessionalContextService contextService;
 private final IProfessionalCopilotInteractionRepository interactionRepository;
 private final ProfessionalCopilotInteractionWriter interactionWriter;
 private final com.dev.quikkkk.modules.management.service.copilot.ProfessionalCopilotProviderRouter provider;

 public CopilotResponse ask(String clientId,String requestedBy,String question,CopilotMode mode){
  var client=clientRepository.findWithUserById(clientId).orElseThrow(()->new BusinessException(CLIENT_PROFILE_NOT_FOUND));
  if(question==null||question.isBlank()) throw new IllegalArgumentException("Pergunta obrigatória");
  if(question.length()>2000) throw new IllegalArgumentException("Pergunta excede 2000 caracteres");
  var context=contextService.getContext(clientId);
  var response=provider.generate(context,question,ProfessionalCopilotProvider.Mode.valueOf(mode.name()));
  var saved=interactionWriter.save(client,requestedBy,question.trim(),response.response(),mode.name(),snapshot(context));
  return new CopilotResponse(saved.getId(),clientId,mode.name(),response.response(),response.suggestions(),context.governanceNote(),saved.getCreatedDate());
 }

 @Transactional(readOnly=true)
 public Page<InteractionResponse> history(String clientId,int page,int size){
  if(!clientRepository.existsById(clientId)) throw new BusinessException(CLIENT_PROFILE_NOT_FOUND);
  return interactionRepository.findByClientIdOrderByCreatedDateDesc(clientId,PageRequest.of(Math.max(0,page),Math.min(Math.max(1,size),50))).map(i->
    new InteractionResponse(i.getId(),i.getMode(),i.getQuestion(),i.getResponse(),i.getCreatedDate()));
 }

 private String snapshot(Student360ProfessionalContextService.ProfessionalContext c){
  return "clientId="+c.clientId()+";attention="+c.attention().total()+";sessions="+c.evolution().performance().sessions()+
    ";adherence="+c.evolution().adherence().adherencePercentage()+";goals="+c.evolution().goals().size();
 }
 public enum CopilotMode { SUMMARY, QUESTION, ACTION_GUIDANCE }
 public record CopilotResponse(String id,String clientId,String mode,String response,List<String> suggestions,String governanceNote,java.time.LocalDateTime createdDate){}
 public record InteractionResponse(String id,String mode,String question,String response,java.time.LocalDateTime createdDate){}
}
