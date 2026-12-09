package com.dev.quikkkk.modules.management.service;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
@Component @RequiredArgsConstructor
public class ProfessionalAutomationEventListener {
 private final ProfessionalEventOutboxService outbox;
 @EventListener
 public void on(ProfessionalDomainEvent event){
  if(event.sourceCode()!=null && event.sourceCode().startsWith("AUTOMATION")) return;
  outbox.enqueue(event);
 }
}