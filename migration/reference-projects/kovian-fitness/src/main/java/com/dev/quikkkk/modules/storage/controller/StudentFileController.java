package com.dev.quikkkk.modules.storage.controller;
import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.storage.dto.*;
import com.dev.quikkkk.modules.storage.entity.StudentFile;
import com.dev.quikkkk.modules.storage.repository.StorageObjectRepository;
import com.dev.quikkkk.modules.storage.repository.StudentFileRepository;
import com.dev.quikkkk.modules.storage.service.ObjectStorageService;
import com.dev.quikkkk.modules.user.service.TrainerClientAccessPolicy;
import com.dev.quikkkk.modules.user.utils.ClientProfileUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
@RestController @RequestMapping("/api/v1/student-files") @RequiredArgsConstructor
public class StudentFileController {
 private final StudentFileRepository repository;
 private final StorageObjectRepository storageRepository;
 private final ObjectStorageService storageService;
 private final TrainerClientAccessPolicy accessPolicy;
 private final ClientProfileUtils clientProfileUtils;

 @GetMapping("/me") @PreAuthorize("hasRole('CLIENT')")
 public List<StudentFile> listMine(){return repository.findByClientIdOrderByCreatedDateDesc(clientProfileUtils.getCurrentClientProfile().getId());}

 @GetMapping("/client/{clientId}") @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
 public List<StudentFile> listClient(@PathVariable String clientId,@AuthenticationPrincipal UserPrincipal principal){
  requireAccess(principal,clientId); return repository.findByClientIdOrderByCreatedDateDesc(clientId);
 }

 @PostMapping("/client/{clientId}/presign") @PreAuthorize("hasAnyRole('ADMIN','TRAINER','CLIENT')")
 public ResponseEntity<StoragePresignResponse> presign(@PathVariable String clientId,@Valid @RequestBody StoragePresignRequest request,@AuthenticationPrincipal UserPrincipal principal){
  requireSelfOrAccess(principal,clientId);
  if(!request.getObjectType().startsWith("STUDENT_")) throw new IllegalArgumentException("Tipo de objeto inválido para arquivo de aluno.");
  request.setEntityType("CLIENT");request.setEntityId(clientId);
  return ResponseEntity.ok(storageService.presignUpload(request,principal));
 }

 @PostMapping("/client/{clientId}") @PreAuthorize("hasAnyRole('ADMIN','TRAINER','CLIENT')")
 public ResponseEntity<StudentFile> create(@PathVariable String clientId,@Valid @RequestBody StudentFileCreateRequest request,@AuthenticationPrincipal UserPrincipal principal){
  requireSelfOrAccess(principal,clientId);
  var object=storageRepository.findByIdAndStatus(request.getStorageObjectId(),"READY").orElseThrow(()->new IllegalArgumentException("Arquivo não está pronto."));
  if(!clientId.equals(object.getEntityId())||!"CLIENT".equals(object.getEntityType())) throw new AccessDeniedException("Arquivo não pertence ao aluno.");
  String category=request.getCategory().trim().toUpperCase(Locale.ROOT);
  if(!Set.of("PROFILE","ASSESSMENT","DOCUMENT","MEDICAL","CONTRACT","OTHER").contains(category)) throw new IllegalArgumentException("Categoria inválida.");
  StudentFile file=new StudentFile();file.setClientId(clientId);file.setStorageObjectId(object.getId());file.setCategory(category);file.setTitle(request.getTitle());file.setDescription(request.getDescription());file.setCreatedBy(principal.id());file.setLastModifiedBy(principal.id());
  return ResponseEntity.status(201).body(repository.save(file));
 }

 @GetMapping("/{fileId}/download") @PreAuthorize("hasAnyRole('ADMIN','TRAINER','CLIENT')")
 public ResponseEntity<Map<String,String>> download(@PathVariable String fileId,@AuthenticationPrincipal UserPrincipal principal){
  StudentFile file=repository.findById(fileId).orElseThrow(()->new IllegalArgumentException("Arquivo não encontrado."));
  requireSelfOrAccess(principal,file.getClientId());
  return ResponseEntity.ok(Map.of("url",storageService.presignDownload(file.getStorageObjectId(),principal)));
 }

 @DeleteMapping("/{fileId}") @PreAuthorize("hasAnyRole('ADMIN','TRAINER','CLIENT')")
 public ResponseEntity<Void> delete(@PathVariable String fileId,@AuthenticationPrincipal UserPrincipal principal){
  StudentFile file=repository.findById(fileId).orElseThrow(()->new IllegalArgumentException("Arquivo não encontrado."));
  requireSelfOrAccess(principal,file.getClientId()); repository.delete(file); storageService.delete(file.getStorageObjectId(),principal); return ResponseEntity.noContent().build();
 }

 private void requireAccess(UserPrincipal p,String clientId){if(!accessPolicy.hasAccess(p,clientId)) throw new AccessDeniedException("Sem acesso operacional ao aluno.");}
 private void requireSelfOrAccess(UserPrincipal p,String clientId){
  if(p.roles().contains("CLIENT")){
   String own=clientProfileUtils.getCurrentClientProfile().getId();
   if(!own.equals(clientId)) throw new AccessDeniedException("Arquivo de outro aluno.");
  } else requireAccess(p,clientId);
 }
}
