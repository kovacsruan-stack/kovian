package com.dev.quikkkk.modules.management.service.copilot;
import com.dev.quikkkk.modules.management.service.Student360ProfessionalContextService;
import org.springframework.stereotype.Component;
import java.util.*;
@Component
public class RuleBasedProfessionalCopilotProvider implements ProfessionalCopilotProvider {
 public Generation generate(Student360ProfessionalContextService.ProfessionalContext c,String question,Mode mode){
  var e=c.evolution(); var a=c.attention(); var suggestions=new ArrayList<String>();
  a.items().stream().limit(3).forEach(x->suggestions.add(x.suggestedAction()));
  if(suggestions.isEmpty()) suggestions.add("Revisar o contexto completo antes de definir uma intervenÃ§Ã£o.");
  String text=switch(mode){
   case SUMMARY -> "Resumo profissional de "+c.clientName()+": "+e.performance().sessions()+" sessÃµes, aderÃªncia "+(e.adherence().adherencePercentage()==null?"sem dados":e.adherence().adherencePercentage()+"%")+", tendÃªncia de performance "+e.performance().trend()+". Existem "+a.total()+" ponto(s) de atenÃ§Ã£o.";
    case QUESTION -> "Para a pergunta \""+question.trim()+"\", o contexto indica "+e.performance().sessions()+" sess��es no per��odo, "+e.adherence().realizedSessions()+" realizadas de "+e.adherence().expectedSessions()+" esperadas e "+e.goals().size()+" metas. Use estes dados como contexto operacional, nǜo como diagn��stico.";
   case ACTION_GUIDANCE -> "As aÃ§Ãµes devem comeÃ§ar pelos pontos de atenÃ§Ã£o existentes e ser validadas pelo profissional antes de qualquer alteraÃ§Ã£o operacional.";
  };
  return new Generation(text,suggestions);
 }
}
