package com.dev.quikkkk.modules.management.service.copilot;

import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

@Component("professionalCopilot")
public class ProfessionalCopilotHealthIndicator implements HealthIndicator {
 private final ProfessionalCopilotProperties properties;
 public ProfessionalCopilotHealthIndicator(ProfessionalCopilotProperties properties){this.properties=properties;}
 @Override public Health health(){
  if(!"openai-compatible".equalsIgnoreCase(properties.provider()))
   return Health.up().withDetail("provider","rules").withDetail("mode","fallback").build();
  boolean configured=!properties.baseUrl().isBlank()&&!properties.apiKey().isBlank()&&!properties.model().isBlank();
  return configured
    ? Health.up().withDetail("provider","openai-compatible").withDetail("model",properties.model()).build()
    : Health.status("DEGRADED").withDetail("provider","openai-compatible").withDetail("reason","missing_configuration").build();
 }
}
