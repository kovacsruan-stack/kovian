package com.dev.quikkkk.modules.storage.controller;
import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.storage.dto.StoragePresignRequest;
import com.dev.quikkkk.modules.storage.dto.StoragePresignResponse;
import com.dev.quikkkk.modules.storage.entity.StorageObject;
import com.dev.quikkkk.modules.storage.service.ObjectStorageService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestController @RequestMapping("/api/v1/storage/objects") @RequiredArgsConstructor
public class ObjectStorageController{
 private final ObjectStorageService service;
 @PostMapping("/presign") @PreAuthorize("isAuthenticated()")
 public ResponseEntity<StoragePresignResponse> presign(@Valid @RequestBody StoragePresignRequest request,@AuthenticationPrincipal UserPrincipal principal){return ResponseEntity.ok(service.presignUpload(request,principal));}
 @PostMapping("/{id}/complete") @PreAuthorize("isAuthenticated()")
 public ResponseEntity<StorageObject> complete(@PathVariable String id,@AuthenticationPrincipal UserPrincipal principal){return ResponseEntity.ok(service.completeUpload(id,principal));}
 @GetMapping("/{id}/download") @PreAuthorize("isAuthenticated()")
 public ResponseEntity<Map<String,String>> download(@PathVariable String id,@AuthenticationPrincipal UserPrincipal principal){return ResponseEntity.ok(Map.of("url",service.presignDownload(id,principal)));}
 @DeleteMapping("/{id}") @PreAuthorize("isAuthenticated()")
 public ResponseEntity<Void> delete(@PathVariable String id,@AuthenticationPrincipal UserPrincipal principal){service.delete(id,principal);return ResponseEntity.noContent().build();}
}
