package com.dev.quikkkk.modules.storage.controller;
import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.storage.dto.StorageObjectResponse;
import com.dev.quikkkk.modules.storage.repository.StorageObjectRepository;
import com.dev.quikkkk.modules.storage.service.ObjectStorageService;
import com.dev.quikkkk.modules.user.service.TrainerClientAccessPolicy;
import com.dev.quikkkk.modules.user.utils.ClientProfileUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController @RequestMapping("/api/v1/students/{clientId}/files") @RequiredArgsConstructor
public class StudentStorageController {
 private final StorageObjectRepository repository;
 private final ObjectStorageService storage;
 private final TrainerClientAccessPolicy access;
 private final ClientProfileUtils clientProfileUtils;
 @GetMapping @PreAuthorize("hasAnyRole('ADMIN','TRAINER','CLIENT')")
 public List<StorageObjectResponse> list(@PathVariable String clientId,@AuthenticationPrincipal UserPrincipal principal){
  authorize(clientId,principal);
  return repository.findAll().stream().filter(o->clientId.equals(o.getEntityId())&&"CLIENT".equalsIgnoreCase(o.getEntityType())&&o.getObjectType().startsWith("STUDENT_")&&!"DELETED".equals(o.getStatus())).map(StorageObjectResponse::from).toList();
 }
 @GetMapping("/{objectId}/download") @PreAuthorize("hasAnyRole('ADMIN','TRAINER','CLIENT')")
 public ResponseEntity<java.util.Map<String,String>> download(@PathVariable String clientId,@PathVariable String objectId,@AuthenticationPrincipal UserPrincipal principal){
  authorize(clientId,principal);
  var object=repository.findById(objectId).orElseThrow(()->new IllegalArgumentException("Arquivo não encontrado."));
  if(!clientId.equals(object.getEntityId())||!"CLIENT".equalsIgnoreCase(object.getEntityType()))throw new AccessDeniedException("Arquivo não pertence ao aluno.");
  return ResponseEntity.ok(java.util.Map.of("url",storage.presignDownload(objectId,principal)));
 }
 private void authorize(String clientId,UserPrincipal p){
  if(p.roles().contains("ADMIN"))return;
  if(p.roles().contains("CLIENT")){if(!clientProfileUtils.getCurrentClientProfile().getId().equals(clientId))throw new AccessDeniedException("Arquivo de outro aluno.");return;}
  if(!access.hasAccess(p,clientId))throw new AccessDeniedException("Sem acesso operacional ao aluno.");
 }
}
