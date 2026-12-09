package com.dev.quikkkk.modules.ai.controller;

import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.ai.dto.StudentContextResponse;
import com.dev.quikkkk.modules.ai.dto.Student360IntelligenceResponse;
import com.dev.quikkkk.modules.ai.service.Student360IntelligenceService;
import com.dev.quikkkk.modules.ai.service.StudentContextService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/v1/ai/students")
@PreAuthorize("hasAnyRole('ADMIN','TRAINER','CLIENT')")
public class StudentContextController {
    private final StudentContextService service;
    private final Student360IntelligenceService intelligenceService;
    public StudentContextController(StudentContextService service, Student360IntelligenceService intelligenceService){this.service=service;this.intelligenceService=intelligenceService;}

    @GetMapping("/{clientId}/context")
    public StudentContextResponse context(@AuthenticationPrincipal UserPrincipal principal,@PathVariable String clientId){
        return new StudentContextResponse(clientId,service.build(principal,clientId),true);
    }
    @GetMapping("/{clientId}/intelligence")
    public Student360IntelligenceResponse intelligence(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String clientId,
            @RequestParam(defaultValue = "28") int days) {
        return intelligenceService.build(principal, clientId, days);
    }

}