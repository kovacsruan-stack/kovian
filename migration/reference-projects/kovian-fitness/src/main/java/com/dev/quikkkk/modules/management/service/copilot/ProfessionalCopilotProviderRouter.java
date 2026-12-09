package com.dev.quikkkk.modules.management.service.copilot;
import org.springframework.stereotype.Component;
import java.util.*;
@Component
public class ProfessionalCopilotProviderRouter implements ProfessionalCopilotProvider {
 private final ProfessionalCopilotProperties properties;
 private final RuleBasedProfessionalCopilotProvider rules;
 private final OpenAICompatibleProfessionalCopilotProvider generative;
 private final com.dev.quikkkk.modules.management.service.AiKnowledgeBaseService knowledge;
 public ProfessionalCopilotProviderRouter(ProfessionalCopilotProperties properties,RuleBasedProfessionalCopilotProvider rules,OpenAICompatibleProfessionalCopilotProvider generative,com.dev.quikkkk.modules.management.service.AiKnowledgeBaseService knowledge){this.properties=properties;this.rules=rules;this.generative=generative;this.knowledge=knowledge;}
 public Generation generate(com.dev.quikkkk.modules.management.service.Student360ProfessionalContextService.ProfessionalContext context,String question,Mode mode){
  StringBuilder snapshot=new StringBuilder();
  snapshot.append("clientId=").append(context.clientId()).append("\n");
  snapshot.append("clientName=").append(context.clientName()).append("\n");
  snapshot.append("performance.sessions=").append(context.evolution().performance().sessions()).append("\n");
  snapshot.append("performance.volumeKg=").append(context.evolution().performance().totalVolumeKg()).append("\n");
  snapshot.append("performance.trend=").append(context.evolution().performance().trend()).append("\n");
  snapshot.append("adherence.expected=").append(context.evolution().adherence().expectedSessions()).append("\n");
  snapshot.append("adherence.realized=").append(context.evolution().adherence().realizedSessions()).append("\n");
  snapshot.append("adherence.percent=").append(context.evolution().adherence().adherencePercentage()).append("\n");
  snapshot.append("attention.count=").append(context.attention().total()).append("\n");
  context.attention().items().stream().limit(10).forEach(i -> snapshot.append("attention=").append(i.code()).append("|").append(i.severity()).append("|").append(i.title()).append("\n"));
  context.evolution().goals().stream().limit(10).forEach(g -> snapshot.append("goal=").append(g.title()).append("|").append(g.status()).append("|").append(g.progressPercentage()).append("|atRisk=").append(g.atRisk()).append("\n"));
  context.followUps().stream().limit(10).forEach(f -> snapshot.append("followUp=").append(f.title()).append("|").append(f.status()).append("|").append(f.priority()).append("\n"));
  String correlationId=java.util.UUID.randomUUID().toString();
  var knowledgeChunks=knowledge.search(question,5,correlationId,context.clientId(),null);
  if(!knowledgeChunks.isEmpty()){
   snapshot.append("knowledge.sources=\\n");
   knowledgeChunks.forEach(c -> snapshot.append("knowledge=").append(c.getDocument().getSource().getName())
    .append("|document=").append(c.getDocument().getTitle())
    .append("|chapter=").append(c.getDocument().getChapter())
    .append("|section=").append(c.getSection())
    .append("|content=").append(c.getContent()).append("\\n"));
   knowledge.markUsed(correlationId);
  }
  if("openai-compatible".equalsIgnoreCase(properties.provider())){
   var result=generative.generate(mode,snapshot.toString(),question);
   if(result.isPresent()) return result.get();
  }
  return rules.generate(context,question,mode);
 }
}
