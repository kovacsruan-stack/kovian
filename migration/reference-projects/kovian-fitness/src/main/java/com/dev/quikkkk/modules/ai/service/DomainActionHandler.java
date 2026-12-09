package com.dev.quikkkk.modules.ai.service;
import com.dev.quikkkk.core.security.UserPrincipal;
import java.util.Map;
public interface DomainActionHandler {
 boolean supports(String actionType);
 Map<String,Object> preview(UserPrincipal actor,String clientId,Map<String,Object> payload);
 Map<String,Object> execute(UserPrincipal actor,String clientId,Map<String,Object> payload);
 Map<String,Object> snapshot(UserPrincipal actor,String clientId,Map<String,Object> payload);
 Map<String,Object> rollback(UserPrincipal actor,String clientId,Map<String,Object> payload,Map<String,Object> beforeState,Map<String,Object> afterState);
}