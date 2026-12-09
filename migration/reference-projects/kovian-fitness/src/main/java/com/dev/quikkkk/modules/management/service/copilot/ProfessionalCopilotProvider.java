package com.dev.quikkkk.modules.management.service.copilot;
import com.dev.quikkkk.modules.management.service.Student360ProfessionalContextService;
import java.util.List;
public interface ProfessionalCopilotProvider {
 Generation generate(Student360ProfessionalContextService.ProfessionalContext context,String question,Mode mode);
 enum Mode { SUMMARY, QUESTION, ACTION_GUIDANCE }
 record Generation(String response,List<String> suggestions){}
}
