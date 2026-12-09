package com.dev.quikkkk.modules.management.service;
import java.util.UUID;
public record ProfessionalDomainEvent(String type,String referenceId,String clientId,String assignee,String actor,String sourceCode,String correlationId) {
 public ProfessionalDomainEvent(String type,String referenceId,String clientId,String assignee,String actor,String sourceCode){this(type,referenceId,clientId,assignee,actor,sourceCode,UUID.randomUUID().toString());}
}