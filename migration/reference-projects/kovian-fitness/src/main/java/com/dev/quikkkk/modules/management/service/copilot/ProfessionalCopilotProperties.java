package com.dev.quikkkk.modules.management.service.copilot;
import org.springframework.boot.context.properties.ConfigurationProperties;
@ConfigurationProperties(prefix="app.copilot")
public record ProfessionalCopilotProperties(
 String provider,String baseUrl,String apiKey,String model,int maxTokens,long timeoutMs,int maxRetries) {
 public ProfessionalCopilotProperties {
  provider=provider==null||provider.isBlank()?"rules":provider;
  baseUrl=baseUrl==null?"":baseUrl;
  model=model==null||model.isBlank()?"":model;
  maxTokens=maxTokens<=0?800:Math.min(maxTokens,4000);
  timeoutMs=timeoutMs<=0?10000:Math.min(timeoutMs,30000);
  maxRetries=Math.max(0,Math.min(maxRetries,2));
 }
}
