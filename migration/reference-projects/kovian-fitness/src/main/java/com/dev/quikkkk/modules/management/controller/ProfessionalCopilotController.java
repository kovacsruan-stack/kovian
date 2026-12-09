package com.dev.quikkkk.modules.management.controller;
import com.dev.quikkkk.modules.management.service.ProfessionalCopilotService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import com.dev.quikkkk.core.security.DistributedRateLimiter;

@RestController @RequestMapping("/api/v1/students") @RequiredArgsConstructor
public class ProfessionalCopilotController {
 private final ProfessionalCopilotService service;
 private final DistributedRateLimiter rateLimiter;
 private final CopilotRateLimitProperties rateLimit;
 @PostMapping("/{clientId}/copilot")
 @PreAuthorize("hasAnyRole('ADMIN','TRAINER') && @trainerClientAccessPolicy.hasAccess(principal, #clientId)")
 public ResponseEntity<ProfessionalCopilotService.CopilotResponse> ask(Authentication auth,@PathVariable String clientId,@Valid @RequestBody AskRequest request){
  String actor=auth.getName();
  if(!rateLimiter.tryAcquire(actor+":"+clientId,rateLimit.requestsPerMinute(),java.time.Duration.ofMinutes(1))) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"Limite de consultas do Copilot excedido. Tente novamente em instantes.");
  return ResponseEntity.ok(service.ask(clientId,auth.getName(),request.question(),request.mode()==null?ProfessionalCopilotService.CopilotMode.QUESTION:request.mode()));
 }
 @GetMapping("/{clientId}/copilot/history")
 @PreAuthorize("hasAnyRole('ADMIN','TRAINER') && @trainerClientAccessPolicy.hasAccess(principal, #clientId)")
 public ResponseEntity<Page<ProfessionalCopilotService.InteractionResponse>> history(@PathVariable String clientId,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){
  return ResponseEntity.ok(service.history(clientId,page,size));
 }
 public record AskRequest(@NotBlank @Size(max=2000) String question,ProfessionalCopilotService.CopilotMode mode){}
}
