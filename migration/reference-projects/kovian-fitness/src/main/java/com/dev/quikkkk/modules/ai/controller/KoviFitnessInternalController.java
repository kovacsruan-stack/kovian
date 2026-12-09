package com.dev.quikkkk.modules.ai.controller;

import com.dev.quikkkk.modules.ai.security.KoviDomainIdentityVerifier;
import com.dev.quikkkk.modules.ai.service.Student360IntelligenceService;
import com.dev.quikkkk.modules.user.repository.IUserRepository;
import com.dev.quikkkk.core.security.UserPrincipal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;
import java.util.*;
import com.dev.quikkkk.modules.ai.dto.KoviFitnessContextContract;

@RestController
@RequestMapping("/api/v1/internal/kovi")
public class KoviFitnessInternalController {
 private final Student360IntelligenceService intelligence;
 private final IUserRepository users;
 private final KoviDomainIdentityVerifier verifier;
 private final ObjectMapper mapper=new ObjectMapper();

 public KoviFitnessInternalController(Student360IntelligenceService intelligence,IUserRepository users,@Value("${app.kovi.domain-federation-secret:}")String secret,StringRedisTemplate redis){
  this.intelligence=intelligence;this.users=users;this.verifier=new KoviDomainIdentityVerifier(secret,redis);
 }

 @PostMapping("/students/{clientId}/context")
 public Map<String,Object> studentContext(@PathVariable String clientId,@RequestBody(required=false) Map<String,Object> body){
  var safe=body==null?Map.<String,Object>of():body;
  var identity=readIdentity(safe);
  authorize(identity,clientId,safe);
  var principal=users.findById(identity.userId()).map(UserPrincipal::from).orElseThrow(()->new ResponseStatusException(HttpStatus.FORBIDDEN,"KOVI identity user does not exist."));
  int days=boundedDays(safe);
  return Map.of("contract",new KoviFitnessContextContract("kovian-fitness","1.1","student_360","/api/v1/internal/kovi/students/{clientId}/context",true),"source","fitness","kind","student_360","studentId",clientId,"windowDays",days,"context",intelligence.build(principal,clientId,days));
 }

 @PostMapping("/students/{clientId}/context/summary")
 public Map<String,Object> studentContextSummary(@PathVariable String clientId,@RequestBody(required=false) Map<String,Object> body){
  var safe=body==null?Map.<String,Object>of():body;
  var identity=readIdentity(safe);
  authorize(identity,clientId,safe);
  var principal=users.findById(identity.userId()).map(UserPrincipal::from).orElseThrow(()->new ResponseStatusException(HttpStatus.FORBIDDEN,"KOVI identity user does not exist."));
  int days=boundedDays(safe);
  var context=intelligence.build(principal,clientId,days);
  return Map.of("contract",new KoviFitnessContextContract("kovian-fitness","1.1","student_360_summary","/api/v1/internal/kovi/students/{clientId}/context/summary",true),"source","fitness","kind","student_360_summary","studentId",clientId,"windowDays",days,"context",context);
 }

 private KoviDomainIdentityVerifier.Identity readIdentity(Map<String,Object> body){
  if(body.get("identity")==null)throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"KOVI domain identity is required.");
  try{return mapper.convertValue(body.get("identity"),KoviDomainIdentityVerifier.Identity.class);}
  catch(Exception e){throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid KOVI domain identity.");}
 }

 private int boundedDays(Map<String,Object> body){
  int days=body.get("days") instanceof Number n?n.intValue():28;
  if(days<1||days>90)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"days must be between 1 and 90.");
  return days;
 }

 private void authorize(KoviDomainIdentityVerifier.Identity identity,String clientId,Map<String,Object> body){
  if(identity==null||!verifier.verify(identity))throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid or expired KOVI identity.");
  boolean validService="kovian-fitness".equals(identity.service())&&"fitness".equals(identity.domain());
  boolean validTool=identity.allowedTools()!=null&&identity.allowedTools().contains("fitness.get_student_context");
  boolean validPermission=identity.permissions()!=null&&identity.permissions().contains("fitness.read");
  boolean validStudent=clientId.equals(String.valueOf(body.get("studentId")));
  boolean validWorkspace=body.get("workspaceId")!=null&&identity.workspaceId().equals(String.valueOf(body.get("workspaceId")));
  boolean validUser=body.get("userId")!=null&&identity.userId().equals(String.valueOf(body.get("userId")));
  if(!(validService&&validTool&&validPermission&&validStudent&&validWorkspace&&validUser))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"KOVI identity is not authorized for this Fitness context.");
 }
}