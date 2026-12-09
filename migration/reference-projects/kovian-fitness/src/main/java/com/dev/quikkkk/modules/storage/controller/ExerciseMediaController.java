package com.dev.quikkkk.modules.storage.controller;
import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.expansion.service.BusinessUnitAccessPolicy;
import com.dev.quikkkk.modules.storage.dto.ExerciseMediaAttachRequest;
import com.dev.quikkkk.modules.storage.entity.ExerciseMedia;
import com.dev.quikkkk.modules.storage.repository.ExerciseMediaRepository;
import com.dev.quikkkk.modules.storage.repository.StorageObjectRepository;
import com.dev.quikkkk.modules.storage.service.ObjectStorageService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
@RestController @RequestMapping("/api/v1/exercises/{exerciseId}/media") @RequiredArgsConstructor
public class ExerciseMediaController {
 private final ExerciseMediaRepository mediaRepository;
 private final StorageObjectRepository storageRepository;
 private final ObjectStorageService storageService;
 private final BusinessUnitAccessPolicy units;

 @GetMapping @PreAuthorize("isAuthenticated()")
 public List<ExerciseMedia> list(@PathVariable String exerciseId) {
  return mediaRepository.findByExerciseIdOrderBySortOrderAscIdAsc(exerciseId);
 }

 @GetMapping("/{mediaId}/download") @PreAuthorize("isAuthenticated()")
 public ResponseEntity<Map<String,String>> download(@PathVariable String exerciseId,@PathVariable String mediaId,@AuthenticationPrincipal UserPrincipal principal) {
  ExerciseMedia media=mediaRepository.findById(mediaId).orElseThrow(()->new IllegalArgumentException("Mídia não encontrada."));
  if(!media.getExerciseId().equals(exerciseId)) throw new IllegalArgumentException("Mídia não pertence ao exercício.");
  return ResponseEntity.ok(Map.of("url",storageService.presignDownload(media.getStorageObjectId(),principal)));
 }

 @PostMapping @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
 public ResponseEntity<ExerciseMedia> attach(@PathVariable String exerciseId,@Valid @RequestBody ExerciseMediaAttachRequest request,@AuthenticationPrincipal UserPrincipal principal) {
  var object=storageRepository.findByIdAndStatus(request.getStorageObjectId(),"READY").orElseThrow(()->new IllegalArgumentException("Arquivo não está pronto."));
  String unit=units.resolve(principal);
  if(!unit.equals(object.getBusinessUnitId())&&!principal.roles().contains("ADMIN")) throw new org.springframework.security.access.AccessDeniedException("Arquivo fora da unidade atual.");
  String type=request.getMediaType().trim().toUpperCase(Locale.ROOT);
  if(!Set.of("VIDEO","IMAGE").contains(type)) throw new IllegalArgumentException("Tipo de mídia inválido.");
  if(("VIDEO".equals(type)&&!"EXERCISE_VIDEO".equals(object.getObjectType()))||("IMAGE".equals(type)&&!"EXERCISE_IMAGE".equals(object.getObjectType()))) throw new IllegalArgumentException("Tipo de mídia incompatível.");
  ExerciseMedia media=new ExerciseMedia();
  media.setExerciseId(exerciseId);media.setStorageObjectId(object.getId());media.setMediaType(type);media.setTitle(request.getTitle());media.setSortOrder(request.getSortOrder());media.setPrimary(request.isPrimary());media.setCreatedBy(principal.id());media.setLastModifiedBy(principal.id());
  return ResponseEntity.status(201).body(mediaRepository.save(media));
 }

 @DeleteMapping("/{mediaId}") @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
 public ResponseEntity<Void> delete(@PathVariable String exerciseId,@PathVariable String mediaId,@AuthenticationPrincipal UserPrincipal principal) {
  ExerciseMedia media=mediaRepository.findById(mediaId).orElseThrow(()->new IllegalArgumentException("Mídia não encontrada."));
  if(!media.getExerciseId().equals(exerciseId)) throw new IllegalArgumentException("Mídia não pertence ao exercício.");
  var object=storageRepository.findById(media.getStorageObjectId()).orElse(null);
  mediaRepository.delete(media);
  if(object!=null) storageService.delete(object.getId(),principal);
  return ResponseEntity.noContent().build();
 }
}
