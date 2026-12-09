package com.dev.quikkkk.modules.management.service;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
@Component @RequiredArgsConstructor
public class ProfessionalDomainEventPublisher {
 private final ApplicationEventPublisher publisher;
 public void publishEvent(ProfessionalDomainEvent event){ publish(event); }
 public void publish(ProfessionalDomainEvent event){
  if(event==null||event.type()==null||event.referenceId()==null) throw new IllegalArgumentException("Evento profissional inválido");
  try{ProfessionalDomainEventType.valueOf(event.type());}catch(IllegalArgumentException ex){throw new IllegalArgumentException("Evento profissional não catalogado: "+event.type(),ex);}
  publisher.publishEvent(event);
 }
 public ProfessionalDomainEvent publish(String type,String referenceId,String clientId,String assignee,String actor,String sourceCode){
  var event=new ProfessionalDomainEvent(type,referenceId,clientId,assignee,actor,sourceCode);publish(event);return event;
 }
}